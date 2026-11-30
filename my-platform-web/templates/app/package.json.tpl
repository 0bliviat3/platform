{
  "name": "__NAME__",
  "version": "0.1.0",
  "private": true,
  "scripts": {
    "dev": "next dev -p __PORT__",
    "build": "next build",
    "start": "next start -p __PORT__",
    "lint": "eslint"
  },
  "dependencies": {
    "@wan/api": "*",
    "@wan/ui": "*",
    "@tanstack/react-query": "^5.108.4",
    "next": "^16.4.6",
    "react": "19.3.0",
    "react-dom": "19.3.0"
  },
  "devDependencies": {
    "@tailwindcss/postcss": "^4.3.4",
    "@types/node": "^20",
    "@types/react": "^19",
    "@types/react-dom": "^19",
    "eslint": "^9",
    "eslint-config-next": "^16.4.6",
    "postcss": "^8.5.23",
    "tailwindcss": "^4.3.4",
    "typescript": "^5"
  }
}
