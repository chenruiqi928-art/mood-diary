import axios from 'axios'

// 只读取公共标签，选中的内容保留在本页。
export async function getTags() {
  const { data } = await axios.get('/api/tags', { timeout: 8000 })
  if (!Array.isArray(data)) throw new Error('标签数据格式有误')
  return data
}
