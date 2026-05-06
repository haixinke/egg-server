export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data: T
  timestamp: number
}

export interface PaginatedData<T> {
  total: number
  page: number
  size: number
  records: T[]
}

export interface User {
  id: number
  nickname: string
  avatarUrl: string | null
  gender: 0 | 1 | 2
  genderDescription: string
  birthDate: string | null
  createdAt: string | null
  aiPetId: number | null
  aiPetName: string | null
  aiPetLevel: number | null
}

export interface AiPet {
  id: number
  name: string
  birthDatetime: string
  eightChar: string
  mainElement: string
  mainElementDescription?: string
  personality: Personality
  level: number
  experience: number
  nextLevelExperience?: number
  createdAt: string
}

export type ElementType = 'metal' | 'wood' | 'water' | 'fire' | 'earth'

export interface Personality {
  rationality: number
  empathy: number
  humor: number
}

export interface PersonalityDetail {
  mainElement: ElementType
  elementTraits: Record<ElementType, number>
  personality: Personality
  growthStage: string
  level: number
  experience: number
  nextLevelExp: number
}

export interface Conversation {
  id: number
  aiPetId: number
  title: string
  messageCount: number
  lastMessageAt: string | null
  createdAt: string
}

export interface Message {
  id: string
  conversationId: number
  role: 1 | 2
  content: string
  emotionAnalysis: EmotionAnalysis | null
  tokensUsed: number | null
  createdAt: string
}

export interface EmotionAnalysis {
  emotion: string
  score: number
  confidence: number
}

export interface Memory {
  id: string
  memoryType: 'fact' | 'emotion' | 'event'
  subject: string
  content: string
  importance: number
  mentionedCount: number
  lastMentionedAt: string | null
  createdAt: string
}

export interface MemoryGraphNode {
  id: string
  label: string
  memoryType: string
  subject: string
  content: string
  importance: number
  createdAt: string
  size: number
  color: string
}

export interface MemoryGraphEdge {
  id?: string
  source: string
  target: string
  relationType: string
  label: string
  weight: number
}

export interface MemoryGraph {
  nodes: MemoryGraphNode[]
  edges: MemoryGraphEdge[]
  nodeCount?: number
  edgeCount?: number
}

export interface AddMemoryRequest {
  memoryType: string
  subject: string
  content: string
  importance: number
}

export interface Knowledge {
  id: string
  title: string
  category: string
  content: string
  updatedAt: string
  createdAt: string
}
