import { defineConfig } from '@hey-api/openapi-ts'

export default defineConfig({
  input: 'http://localhost:8080/v3/api-docs', // ① où LIRE la doc
  output: 'app/client', // ② où ÉCRIRE le code
  plugins: ['@hey-api/client-nuxt'] // ③ QUEL client utiliser
})
