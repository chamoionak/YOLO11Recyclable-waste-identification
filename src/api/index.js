import axios from 'axios'

const API_BASE = process.env.NODE_ENV === 'production' ? '/api' : '/api'

const request = axios.create({
  baseURL: API_BASE,
  timeout: 30000,
})

export const getHealth = () => request.get('/health')
export const getClasses = () => request.get('/classes')
export const predictImage = (formData) => request.post('/predict', formData)
export const predictFrame = (payload) => request.post('/predict/frame', payload)
export const saveCameraFrame = (payload) => request.post('/history/save-frame', payload)

export const getHistory = (params) => request.get('/history', { params })
export const getHistoryDetail = (id) => request.get(`/history/${id}`)
export const deleteHistory = (id) => request.delete(`/history/${id}`)
export const batchDeleteHistory = (ids) => request.delete('/history/batch', { data: { ids } })
export const clearHistory = () => request.delete('/history/clear')

export const getStatsOverview = () => request.get('/stats/overview')

export default request
