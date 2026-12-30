import request from '../utils/request'

// 查询指定月份的心情日历
export function getCalendar(month) {
  return request.get('/statistics/calendar', {
    params: {
      month
    }
  })
}

// 查询首页统计概览
export function getOverview() {
  return request.get('/statistics/overview')
}

// 查询最近7天或30天的情绪趋势
export function getTrend(days = 7) {
  return request.get('/statistics/trend', {
    params: {
      days
    }
  })
}
// 查询心情分布统计
export function getMoodDistribution(days = 7) {
  return request.get('/statistics/distribution', {
    params: {
      days
    }
  })
}

// 查询影响因素统计
export function getFactorStatistics(days = 7) {
  return request.get('/statistics/factors', {
    params: {
      days
    }
  })
}

// 生成本周AI情绪周报
export function generateWeeklyReport() {
  return request.post('/reports/weekly', null, {
    timeout: 45000
  })
}

// 查询当前用户本周已保存的AI情绪周报
export function getWeeklyReport() {
  return request.get('/reports/weekly')
}

// 分页查询历史周报
export function getWeeklyReportHistory(page = 1, pageSize = 5) {
  return request.get('/reports/history', {
    params: { page, pageSize }
  })
}

// 查询周报详情
export function getWeeklyReportDetail(id) {
  return request.get(`/reports/${id}`)
}

// 删除指定周报
export function deleteWeeklyReport(id) {
  return request.delete(`/reports/${id}`)
}

// 查询指定年份的情绪热力图数据
export function getYearlyHeatmap(year) {
  return request.get('/statistics/heatmap', {
    params: {
      year
    }
  })
}

// 查询用户连续记录统计
export function getRecordStreak() {
  return request.get('/statistics/streak')
}

// 生成近30天的AI情绪规律洞察
export function generateMoodInsight() {
  return request.post('/statistics/insight', null, {
    timeout: 45000
  })
}
