<script setup lang="ts">

</script>

<template>
  <header class="flex items-center justify-between gap-4 px-4 py-3 border-b border-default">
    <NuxtLink to="/">
      <AppLogo class="w-auto h-8 shrink-0" />
    </NuxtLink>

    <p>void</p>

    <!-- Temporaire : bascule clair / sombre pour tester le thème -->
    <UColorModeButton />
  </header>
</template>
