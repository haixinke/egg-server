import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { AiPet, PersonalityDetail } from '../types'
import { getMyPets, getPetPersonality } from '../api/aiPet'

export const usePetStore = defineStore('pet', () => {
  const pets = ref<AiPet[]>([])
  const currentPet = ref<AiPet | null>(null)
  const personality = ref<PersonalityDetail | null>(null)
  const loading = ref(false)

  const petCount = computed(() => pets.value.length)
  const hasMultiplePets = computed(() => pets.value.length > 1)

  async function fetchPets() {
    loading.value = true
    try {
      const res = await getMyPets()
      const petData = res.data as AiPet[] | AiPet | null
      if (Array.isArray(petData)) {
        pets.value = petData
      } else if (petData) {
        pets.value = [petData]
      } else {
        pets.value = []
      }
      if (!currentPet.value && pets.value.length > 0) {
        currentPet.value = pets.value[0]
      }
    } catch {
      pets.value = []
    } finally {
      loading.value = false
    }
  }

  async function fetchPersonality(petId: string) {
    try {
      const res = await getPetPersonality(petId)
      personality.value = res.data
    } catch {
      // Silently fail — personality data is non-critical
    }
  }

  function selectPet(pet: AiPet) {
    currentPet.value = pet
  }

  function addPet(pet: AiPet) {
    pets.value = [...pets.value, pet]
  }

  return { pets, currentPet, personality, loading, petCount, hasMultiplePets, fetchPets, fetchPersonality, selectPet, addPet }
})
