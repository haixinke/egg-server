<template>
  <div class="min-h-screen flex flex-col">
    <!-- Desktop Navigation -->
    <header class="fixed top-0 left-0 right-0 z-50 h-12 flex items-center px-6"
            style="background: rgba(0, 0, 0, 0.8); backdrop-filter: saturate(180%) blur(20px); -webkit-backdrop-filter: saturate(180%) blur(20px);">
      <div class="flex items-center">
        <span class="text-white text-[17px] font-semibold" style="font-family: var(--font-display)">AI 情感陪伴</span>
      </div>
      <nav class="flex-1 flex items-center justify-center gap-6">
        <router-link
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="text-xs text-white/80 hover:text-white transition-colors"
          active-class="!text-white underline underline-offset-4"
        >
          {{ item.label }}
        </router-link>
      </nav>
      <div class="flex items-center gap-4">
        <router-link
          v-if="authStore.isLoggedIn"
          to="/profile"
          class="w-7 h-7 rounded-full bg-white/10 flex items-center justify-center text-white text-xs font-medium hover:bg-white/20 transition-colors"
        >
          {{ authStore.user?.nickname?.[0] || '?' }}
        </router-link>
      </div>
    </header>

    <!-- Mobile Navigation Toggle -->
    <button
      class="lg:hidden fixed top-3 right-4 z-[60] p-1 text-white"
      @click="mobileMenuOpen = !mobileMenuOpen"
    >
      <Menu v-if="!mobileMenuOpen" :size="20" />
      <X v-else :size="20" />
    </button>

    <!-- Mobile Navigation Overlay -->
    <div
      v-if="mobileMenuOpen"
      class="lg:hidden fixed inset-0 z-[55] flex items-center justify-center"
      style="background: rgba(0, 0, 0, 0.95);"
      @click="mobileMenuOpen = false"
    >
      <nav class="flex flex-col items-center gap-8">
        <router-link
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="text-2xl text-white/80 hover:text-white transition-colors"
          active-class="!text-white"
          @click="mobileMenuOpen = false"
        >
          {{ item.label }}
        </router-link>
        <router-link
          v-if="authStore.isLoggedIn"
          to="/profile"
          class="text-2xl text-white/80 hover:text-white transition-colors"
          @click="mobileMenuOpen = false"
        >
          个人中心
        </router-link>
      </nav>
    </div>

    <main class="flex-1 pt-12 overflow-hidden">
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { Menu, X } from 'lucide-vue-next'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const mobileMenuOpen = ref(false)

const navItems = [
  { path: '/chat', label: '聊天' },
  { path: '/pets', label: '我的宠物' },
  { path: '/memory', label: '记忆' },
  { path: '/knowledge', label: '知识库' },
]
</script>
