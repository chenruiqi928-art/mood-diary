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