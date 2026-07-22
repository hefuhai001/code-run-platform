import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
})

export interface QuestionPageResponse {
  code: number
  message: string
  data: {
    records: Question[]
    total: number
    current: number
    size: number
  }
}

export interface QuestionDetailResponse {
  code: number
  message: string
  data: {
    question: Question
    sampleCases: QuestionTestCase[]
  }
}

export interface Question {
  id: number
  title: string
  difficulty: number
  content: string
  functionSignature: Record<string, string>
  supportedLanguages: string[]
  timeLimit: number
  memoryLimit: number
  status: number
  createdAt: string
  updatedAt: string
}

export interface QuestionTestCase {
  id: number
  questionId: number
  input: string
  expectedOutput: string
  isSample: number
  sortOrder: number
}

export interface RunCodeRequest {
  language: string
  code: string
}

export interface JudgeResult {
  status: string
  passedCount: number
  totalCount: number
  caseResults: TestCaseResult[]
  errorMessage?: string
}

export interface TestCaseResult {
  index: number
  status: string
  actualOutput: string
  expectedOutput: string
  timeUsed: number
  errorMessage?: string
}

export interface QuestionSubmission {
  id: number
  userId: number
  questionId: number
  language: string
  code: string
  status: string
  passedCount: number
  totalCount: number
  result: string
  createdAt: string
  updatedAt: string
}

export function pageQuestions(params: {
  pageNum?: number
  pageSize?: number
  keyword?: string
  difficulty?: number
}) {
  return api.get<QuestionPageResponse>('/question/page', { params })
}

export function getQuestionDetail(id: number) {
  return api.get<QuestionDetailResponse>(`/question/${id}`)
}

export function runCode(id: number, payload: RunCodeRequest) {
  return api.post<{ code: number; message: string; data: JudgeResult }>(`/question/${id}/run`, payload)
}

export function submitCode(id: number, payload: RunCodeRequest) {
  return api.post<{ code: number; message: string; data: QuestionSubmission }>(`/question/${id}/submit`, payload)
}

export function getSubmission(id: number) {
  return api.get<{ code: number; message: string; data: QuestionSubmission }>(`/question/submission/${id}`)
}

export function listQuestionSubmissions(id: number) {
  return api.get<{ code: number; message: string; data: QuestionSubmission[] }>(`/question/${id}/submissions`)
}

export function listAllSubmissions() {
  return api.get<{ code: number; message: string; data: QuestionSubmission[] }>('/question/submissions')
}
