<script setup lang="ts">
const theme = {
  token: {
    colorPrimary: '#7f4728',
    colorLink: '#7f4728',
    colorLinkHover: '#6a3a22',
    colorSuccess: '#22c55e',
    colorWarning: '#f59e0b',
    colorError: '#ef4444',
    borderRadius: 6,
  },
  components: {
    Button: {
      primaryColor: '#fff',
    },
    Input: {
      activeBorderColor: '#7f4728',
      hoverBorderColor: '#a36b4a',
    },
    Select: {
      activeBorderColor: '#7f4728',
      hoverBorderColor: '#a36b4a',
    },
  },
}
</script>

<template>
  <a-config-provider :theme="theme">
    <router-view />
  </a-config-provider>
</template>
