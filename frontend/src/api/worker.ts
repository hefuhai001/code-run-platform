import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
})

export interface CreateTaskPayload {
  language: string
  code: string
  args: string[]
}

export interface CreateTaskResponse {
  code: number
  message: string
  data: {
    exeName: string
    [key: string]: any
  }
}

export interface TaskResultResponse {
  code: number
  message: string
  data: {
    status?: string
    output?: string
    error?: string
    exitCode?: number
    [key: string]: any
  }
}

export function createTask(payload: CreateTaskPayload) {
  return api.post<CreateTaskResponse>('/worker/create', payload)
}

export function getTaskResult(exeName: string) {
  return api.get<TaskResultResponse>(`/worker/result/${exeName}`)
}
