// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
  modules: [
    '@nuxt/eslint',
    '@nuxt/ui'
  ],

  devtools: {
    enabled: true
  },

  css: ['~/assets/css/main.css'],

  runtimeConfig: {
    public: {
      // Même origine que le front : les appels passent par Nuxt, qui les transmet au back.
      apiBase: '/api/v1'
    }
  },

  routeRules: {
    // Pages construites dans le navigateur : le jeton n'existe que là.
    '/**': { ssr: false },
    // Sauf l'accueil, public : construit par le serveur à chaque visite (sans jeton, donc les recettes publiques).
    '/': { ssr: true },
    // Relais vers le back : le navigateur ne parle qu'à Nuxt, donc pas de CORS.
    '/api/v1/**': { proxy: 'http://localhost:8080/api/v1/**' }
  },

  compatibilityDate: '2026-06-30',

  eslint: {
    config: {
      stylistic: {
        commaDangle: 'never',
        braceStyle: '1tbs'
      }
    }
  }
})
