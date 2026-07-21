<script setup lang="ts">
const theme = {
  token: {
    colorPrimary: '#06b6d4',
    colorLink: '#06b6d4',
    colorLinkHover: '#22d3ee',
    colorSuccess: '#10b981',
    colorWarning: '#f59e0b',
    colorError: '#ef4444',
    borderRadius: 8,
  },
  components: {
    Button: {
      primaryColor: '#fff',
    },
    Input: {
      activeBorderColor: '#06b6d4',
      hoverBorderColor: '#22d3ee',
    },
    Select: {
      activeBorderColor: '#06b6d4',
      hoverBorderColor: '#22d3ee',
    },
  },
}
</script>

<template>
  <a-config-provider :theme="theme">
    <router-view />
  </a-config-provider>
</template>
