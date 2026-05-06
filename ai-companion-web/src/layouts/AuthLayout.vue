<template>
  <div class="min-h-screen flex items-center justify-center bg-bg-dark">
    <div class="w-full max-w-md px-8">
      <div class="text-center mb-10">
        <h1 class="text-[56px] font-semibold text-text-white leading-[1.07] tracking-[-0.028px]"
            style="font-family: var(--font-display)">
          AI 情感陪伴
        </h1>
        <p class="text-[21px] text-text-white-secondary mt-2 leading-[1.19]"
           style="font-family: var(--font-display)">
          像一个非常懂你的睿智老朋友
        </p>
      </div>
      <slot />
    </div>
  </div>
</template>
