<script setup lang="ts">
const theme = {
  token: {
    colorPrimary: '#007AFF',
    colorLink: '#007AFF',
    colorLinkHover: '#0056D3',
    colorSuccess: '#34C759',
    colorWarning: '#FF9500',
    colorError: '#FF3B30',
    borderRadius: 8,
  },
  components: {
    Button: {
      primaryColor: '#fff',
    },
    Input: {
      activeBorderColor: '#007AFF',
      hoverBorderColor: '#007AFF',
    },
    Select: {
      activeBorderColor: '#007AFF',
      hoverBorderColor: '#007AFF',
    },
  },
}
</script>

<template>
  <a-config-provider :theme="theme">
    <router-view />
  </a-config-provider>
</template>
