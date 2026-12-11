package com.wan.core.db;

import com.wan.core.logging.DbCallSummary;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.mapping.ParameterMode;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.ExceptionUtil;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.slf4j.spi.LoggingEventBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * DB 호출 로그. MyBatis 를 거치는 모든 호출에 대해 프로시저 이름, 넘긴 값, 걸린 시간, 결과 건수를 한 줄로 남긴다.
 * Mapper 나 서비스에는 아무것도 추가하지 않아도 된다.
 * <pre>
 * DB NoteMapper.findAll 12 ms rows=11 [ownerId=alice, keyword=회의]
 * </pre>
 * <ul>
 *   <li>{@value #SLOW_MS} ms 이상 걸렸거나 실패하면 WARN, 그 밖에는 INFO ({@link QuietDbLog} 를 붙인 Mapper 메서드는 DEBUG)</li>
 *   <li>값은 Mapper XML 의 {@code #{이름}} 순서대로 남긴다. 이름이 비밀값을 뜻하면 가리고, 긴 값은 자르고, 전체가 너무 길면 뒤를 생략한다.
 *       <b>비밀값을 넘기는 파라미터는 이름에 password, token, secret 같은 말이 들어가게 짓는다.</b>
 *   개인정보는 서비스가 {@code wan.db-log.masked-names} 에 이름을 지정해 가린다. ({@link DbLogProperties})</li>
 *   <li>프로시저의 실행 시간 전체를 잰다. 프로시저 안의 어느 문장이 느린지는 알 수 없다.</li>
 * </ul>
 * <p>사용처: MyBatisConfiguration 이 등록 (core 를 쓰는 모든 서비스)
 */
@Slf4j
@Intercepts({
	@Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}),
	@Signature(type = Executor.class, method = "query",
		args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class})
})
public class DbCallLogInterceptor implements Interceptor {

	/** 이 시간(밀리초) 이상 걸리면 느린 호출로 보고 WARN 으로 남긴다. */
	private static final long SLOW_MS = 1000;

	/** 값 하나를 로그에 남기는 최대 글자 수 */
	private static final int MAX_VALUE_LENGTH = 200;

	/** 한 호출의 파라미터("이름=값")를 모두 합쳐 남기는 최대 글자 수. 넘으면 뒤는 생략한다. */
	private static final int MAX_PARAMS_LENGTH = 2000;

	/** SQL 에서 프로시저 이름을 꺼낸다. 예) {CALL SP_NOTE_SELECT(?)} */
	private static final Pattern PROCEDURE_PATTERN = Pattern.compile("\\bCALL\\s+([A-Za-z0-9_.]+)", Pattern.CASE_INSENSITIVE);

	/** 이 말이 들어간 이름의 파라미터는 값을 가린다. */
	private static final Pattern SENSITIVE_NAME_PATTERN =
		Pattern.compile("password|passwd|pwd|secret|token|accesskey|apikey|authkey", Pattern.CASE_INSENSITIVE);

	/** Mapper 메서드별 {@link QuietDbLog} 여부 */
	private final Map<String, Boolean> quietStatements = new ConcurrentHashMap<>();

	/** 서비스가 지정한 개인정보 파라미터 이름 (소문자) */
	private final Set<String> maskedNames;

	/** @param maskedNames 값을 가릴 파라미터 이름 ({@link DbLogProperties#maskedNames()}) */
	public DbCallLogInterceptor(List<String> maskedNames) {
		this.maskedNames = maskedNames.stream()
			.map(name -> name.trim().toLowerCase(Locale.ROOT))
			.collect(Collectors.toUnmodifiableSet());
	}

	@Override
	public Object intercept(Invocation invocation) throws Throwable {
		MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
		Object parameter = invocation.getArgs()[1];
		long startedAt = System.nanoTime();
		try {
			Object result = invocation.proceed();
			write(statement, parameter, elapsedMs(startedAt), result, null);
			return result;
		} catch (Throwable e) {
			write(statement, parameter, elapsedMs(startedAt), null, ExceptionUtil.unwrapThrowable(e));
			throw e; // 예외는 그대로 넘긴다. 내용은 공통 예외 처리기가 기록한다.
		}
	}

	/** 로그 한 줄을 남긴다. 로그를 만들다 실패해도 DB 호출의 결과에는 영향을 주지 않는다. */
	private void write(MappedStatement statement, Object parameter, long elapsedMs, Object result, Throwable failure) {
		try {
			BoundSql boundSql = statement.getBoundSql(parameter);
			String mapper = shortName(statement.getId());
			Matcher matcher = PROCEDURE_PATTERN.matcher(boundSql.getSql());
			String procedure = matcher.find() ? matcher.group(1) : null;
			String target = procedure != null ? procedure : mapper;
			DbCallSummary.add(target, elapsedMs); // 요청 완료 로그의 요약에 더한다.
			String params = describeParameters(statement.getConfiguration(), boundSql);
			Integer rows = rowsOf(result);

			LoggingEventBuilder event;
			if (failure != null || elapsedMs >= SLOW_MS) {
				event = log.atWarn();
			} else {
				event = isQuiet(statement.getId()) ? log.atDebug() : log.atInfo();
			}
			event = event.addKeyValue("mapper", mapper)
				.addKeyValue("params", params)
				.addKeyValue("elapsedMs", elapsedMs)
				.addKeyValue("success", failure == null);
			if (procedure != null) {
				event = event.addKeyValue("spName", procedure);
			}
			if (rows != null) {
				event = event.addKeyValue("rows", rows);
			}
			if (failure == null) {
				event.log("DB {} {} ms rows={} [{}]", target, elapsedMs, rows, params);
			} else {
				event.log("DB 실패 {} {} ms type={} [{}]", target, elapsedMs, failure.getClass().getName(), params);
			}
		} catch (RuntimeException e) {
			log.warn("DB 호출 로그를 남기지 못했습니다 type = {}", e.getClass().getName());
		}
	}

	/** Mapper 메서드에 {@link QuietDbLog} 가 붙었는지 확인한다. 호출마다 다시 찾지 않게 결과를 기억한다. */
	private boolean isQuiet(String statementId) {
		return quietStatements.computeIfAbsent(statementId, DbCallLogInterceptor::findQuietDbLog);
	}

	/** com.wan.….NoteMapper.insert 에서 인터페이스와 메서드를 찾는다. 인터페이스가 없는 Mapper XML 은 해당 없음 */
	private static boolean findQuietDbLog(String statementId) {
		int dot = statementId.lastIndexOf('.');
		String methodName = statementId.substring(dot + 1);
		try {
			return Arrays.stream(Resources.classForName(statementId.substring(0, dot)).getMethods())
				.anyMatch(method -> method.getName().equals(methodName) && method.isAnnotationPresent(QuietDbLog.class));
		} catch (ClassNotFoundException e) {
			return false;
		}
	}

	/** 넘긴 값을 "이름=값, 이름=값" 으로 만든다. 프로시저가 돌려주기만 하는 값(OUT)은 뺀다. */
	private String describeParameters(Configuration configuration, BoundSql boundSql) {
		List<String> parts = new ArrayList<>();
		int length = 0;
		for (ParameterMapping mapping : boundSql.getParameterMappings()) {
			if (mapping.getMode() == ParameterMode.OUT) {
				continue;
			}
			String name = mapping.getProperty();
			String value;
			if (SENSITIVE_NAME_PATTERN.matcher(name).find()) {
				value = "****";
			} else {
				// 개인정보는 값이 있는지만 남긴다. (null 이면 null 로 보여서 "안 넘어왔다"는 것은 알 수 있다)
				Object raw = valueOf(configuration, boundSql, name);
				value = raw != null && isMasked(name) ? "****" : describeValue(raw);
			}
			String part = name + "=" + value;
			length += part.length();
			if (length > MAX_PARAMS_LENGTH) { // 목록을 넘기는 일괄 처리에서 한 줄이 끝없이 길어지지 않게 여기서 멈춘다.
				parts.add("... (이하 생략)");
				break;
			}
			parts.add(part);
		}
		return String.join(", ", parts);
	}

	/** 파라미터 이름에 해당하는 값을 꺼낸다. MyBatis 가 SQL 에 값을 넣을 때와 같은 순서로 찾는다. */
	private static Object valueOf(Configuration configuration, BoundSql boundSql, String name) {
		Object parameter = boundSql.getParameterObject();
		if (boundSql.hasAdditionalParameter(name)) { // foreach, bind 가 만든 값
			return boundSql.getAdditionalParameter(name);
		}
		if (parameter == null) {
			return null;
		}
		if (configuration.getTypeHandlerRegistry().hasTypeHandler(parameter.getClass())) { // 값 하나만 넘긴 경우
			return parameter;
		}
		MetaObject metaObject = configuration.newMetaObject(parameter);
		return metaObject.getValue(name);
	}

	private static String describeValue(Object value) {
		if (value == null) {
			return "null";
		}
		if (value instanceof byte[] bytes) {
			return "(binary " + bytes.length + " bytes)";
		}
		String text = value.toString().replace('\r', ' ').replace('\n', ' ');
		return text.length() <= MAX_VALUE_LENGTH ? text : text.substring(0, MAX_VALUE_LENGTH) + "...";
	}

	/** 조회는 결과 건수, 변경은 DB 가 알려 준 건수. 알 수 없으면 null */
	private static Integer rowsOf(Object result) {
		if (result instanceof List<?> list) {
			return list.size();
		}
		return result instanceof Integer count ? count : null;
	}

	/** com.wan.memo.note.mapper.NoteMapper.findAll -> NoteMapper.findAll */
	private static String shortName(String statementId) {
		int method = statementId.lastIndexOf('.');
		int type = statementId.lastIndexOf('.', method - 1);
		return statementId.substring(type + 1);
	}

	/** #{req.memo} 처럼 점으로 이어진 이름은 마지막 부분으로 판단한다. */
	private boolean isMasked(String name) {
		String last = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
		return maskedNames.contains(last);
	}

	private static long elapsedMs(long startedAt) {
		return (System.nanoTime() - startedAt) / 1_000_000;
	}
}
