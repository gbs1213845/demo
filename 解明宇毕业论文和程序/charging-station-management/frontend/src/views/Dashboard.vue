<template>
  <div class="dashboard">
    <h2>首页</h2>
    <el-row :gutter="20" class="statistics-row">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: #409EFF;">
              <i class="el-icon-s-platform"></i>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ statistics.totalStations }}</div>
              <div class="stat-label">{{ userType === 2 ? '充电桩总数' : '可用充电桩' }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: #67C23A;">
              <i class="el-icon-tickets"></i>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ statistics.totalReservations }}</div>
              <div class="stat-label">{{ userType === 2 ? '预约总数' : '我的预约' }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: #E6A23C;">
              <i class="el-icon-document"></i>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ statistics.totalRecords }}</div>
              <div class="stat-label">{{ userType === 2 ? '充电记录' : '我的充电记录' }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: #F56C6C;">
              <i class="el-icon-money"></i>
            </div>
            <div class="stat-info">
              <div class="stat-value">¥{{ statistics.totalRevenue }}</div>
              <div class="stat-label">{{ userType === 2 ? '总收入' : '我的总消费' }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 管理员可视化图表 -->
    <div v-if="userType === 2" class="charts-section">
      <el-row :gutter="20">
        <el-col :span="12">
          <el-card>
            <div slot="header" class="card-header">
              <span>每日收入趋势（最近7天）</span>
            </div>
            <div ref="revenueChart" style="width: 100%; height: 300px;"></div>
          </el-card>
        </el-col>
        <el-col :span="12">
          <el-card>
            <div slot="header" class="card-header">
              <span>充电桩使用统计</span>
            </div>
            <div ref="stationUsageChart" style="width: 100%; height: 300px;"></div>
          </el-card>
        </el-col>
      </el-row>
      <el-row :gutter="20" style="margin-top: 20px;">
        <el-col :span="12">
          <el-card>
            <div slot="header" class="card-header">
              <span>预约状态分布</span>
            </div>
            <div ref="reservationStatusChart" style="width: 100%; height: 300px;"></div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <!-- 普通用户可视化图表 -->
    <div v-if="userType === 1" class="charts-section">
      <el-row :gutter="20">
        <el-col :span="12">
          <el-card>
            <div slot="header" class="card-header">
              <span>每日消费趋势（最近7天）</span>
            </div>
            <div ref="costChart" style="width: 100%; height: 300px;"></div>
          </el-card>
        </el-col>
        <el-col :span="12">
          <el-card>
            <div slot="header" class="card-header">
              <span>充电次数统计（最近6个月）</span>
            </div>
            <div ref="chargingByMonthChart" style="width: 100%; height: 300px;"></div>
          </el-card>
        </el-col>
      </el-row>
      <el-row :gutter="20" style="margin-top: 20px;">
        <el-col :span="12">
          <el-card>
            <div slot="header" class="card-header">
              <span>充电桩使用分布</span>
            </div>
            <div ref="stationDistributionChart" style="width: 100%; height: 300px;"></div>
          </el-card>
        </el-col>
        <el-col :span="12">
          <el-card>
            <div slot="header" class="card-header">
              <span>最近使用的充电桩</span>
            </div>
            <div v-if="recentStations.length === 0" class="empty-tip">暂无最近使用记录</div>
            <el-table v-else :data="recentStations" border stripe size="small">
              <el-table-column prop="stationName" label="充电桩名称" align="center"></el-table-column>
              <el-table-column prop="location" label="位置" align="center"></el-table-column>
              <el-table-column prop="stationType" label="类型" align="center" width="80">
                <template slot-scope="scope">
                  {{ scope.row.stationType === 1 ? '慢充' : '快充' }}
                </template>
              </el-table-column>
              <el-table-column prop="currentStatus" label="状态" align="center" width="80">
                <template slot-scope="scope">
                  <el-tag :type="getStatusType(scope.row.currentStatus)" size="mini">
                    {{ getStatusText(scope.row.currentStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  name: 'Dashboard',
  data() {
    return {
      statistics: {
        totalStations: 0,
        totalReservations: 0,
        totalRecords: 0,
        totalRevenue: 0
      },
      userType: 1,
      userId: null,
      recentStations: [],
      mostUsedStations: [],
      chartInstances: {} // 存储图表实例
    }
  },
  mounted() {
    // 获取当前用户信息
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    this.userId = user.id || null
    this.userType = user.userType || 1
    
    this.loadStatistics()
    // 加载图表数据
    if (this.userType === 2) {
      this.loadAdminCharts()
    } else if (this.userType === 1 && this.userId) {
      this.loadUserCharts()
      this.loadRecentStations()
    }
    
    // 添加窗口resize监听
    window.addEventListener('resize', this.handleResize)
  },
  beforeDestroy() {
    // 销毁所有图表实例
    Object.values(this.chartInstances).forEach(chart => {
      if (chart) {
        chart.dispose()
      }
    })
    // 移除窗口resize监听
    window.removeEventListener('resize', this.handleResize)
  },
  methods: {
    async loadStatistics() {
      try {
        const params = {}
        // 普通用户需要传递userId和userType
        if (this.userType === 1 && this.userId) {
          params.userId = this.userId
          params.userType = this.userType
        } else if (this.userType === 2) {
          params.userType = this.userType
        }
        const res = await this.$http.post('/bill/statistics', params)
        if (res.data.code === 200) {
          const data = res.data.data
          this.statistics.totalStations = data.totalStations || 0
          this.statistics.totalReservations = data.totalReservations || 0
          this.statistics.totalRecords = data.totalRecords || 0
          // 格式化金额显示
          const revenue = data.totalRevenue || 0
          this.statistics.totalRevenue = typeof revenue === 'number' ? revenue.toFixed(2) : parseFloat(revenue.toString()).toFixed(2)
        }
      } catch (error) {
        console.error('加载统计数据失败', error)
        this.$message.error('加载统计数据失败')
      }
    },
    async loadRecentStations() {
      try {
        // 获取最近使用的充电记录
        const res = await this.$http.post('/chargingRecord/query_recent', {
          userId: this.userId,
          limit: 5
        })
        if (res.data.code === 200 && res.data.data.records && res.data.data.records.length > 0) {
          const records = res.data.data.records
          // 提取充电桩ID列表
          const stationIds = [...new Set(records.map(r => r.stationId).filter(id => id != null))]
          if (stationIds.length > 0) {
            // 获取充电桩详情
            const stationRes = await this.$http.post('/chargingStation/query_by_ids', {
              ids: stationIds
            })
            if (stationRes.data.code === 200) {
              // 按使用时间排序
              const stationMap = {}
              stationRes.data.data.forEach(station => {
                stationMap[station.id] = station
              })
              this.recentStations = records
                .filter(r => stationMap[r.stationId])
                .map(r => stationMap[r.stationId])
                .filter((station, index, self) => self.findIndex(s => s.id === station.id) === index)
                .slice(0, 5)
            }
          }
        }
      } catch (error) {
        console.error('加载最近使用的充电桩失败', error)
      }
    },
    async loadMostUsedStations() {
      try {
        // 获取最常使用的充电桩
        const res = await this.$http.post('/chargingRecord/query_most_used', {
          userId: this.userId,
          limit: 5
        })
        if (res.data.code === 200 && res.data.data.records && res.data.data.records.length > 0) {
          const records = res.data.data.records
          // 提取充电桩ID列表
          const stationIds = records.map(r => r.stationId).filter(id => id != null)
          if (stationIds.length > 0) {
            // 获取充电桩详情
            const stationRes = await this.$http.post('/chargingStation/query_by_ids', {
              ids: stationIds
            })
            if (stationRes.data.code === 200) {
              const stationMap = {}
              stationRes.data.data.forEach(station => {
                stationMap[station.id] = station
              })
              // 合并使用次数信息
              this.mostUsedStations = records
                .filter(r => stationMap[r.stationId])
                .map(r => {
                  const station = stationMap[r.stationId]
                  return {
                    ...station,
                    usageCount: r.usageCount
                  }
                })
            }
          }
        }
      } catch (error) {
        console.error('加载最常使用的充电桩失败', error)
      }
    },
    getStatusType(status) {
      const map = { 1: 'success', 2: 'warning', 3: 'danger' }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = { 1: '空闲', 2: '充电中', 3: '故障' }
      return map[status] || '未知'
    },
    async loadAdminCharts() {
      try {
        const res = await this.$http.post('/bill/chart_data_admin')
        if (res.data.code === 200) {
          const data = res.data.data
          this.$nextTick(() => {
            this.initRevenueChart(data.revenueByDate || [])
            this.initStationUsageChart(data.stationUsage || [])
            this.initReservationStatusChart(data.reservationStatus || {})
          })
        }
      } catch (error) {
        console.error('加载管理员图表数据失败', error)
      }
    },
    async loadUserCharts() {
      try {
        const res = await this.$http.post('/bill/chart_data_user', { userId: this.userId })
        if (res.data.code === 200) {
          const data = res.data.data
          this.$nextTick(() => {
            this.initCostChart(data.costByDate || [])
            this.initChargingByMonthChart(data.chargingByMonth || [])
            this.initStationDistributionChart(data.stationDistribution || [])
          })
        }
      } catch (error) {
        console.error('加载用户图表数据失败', error)
      }
    },
    initRevenueChart(data) {
      const chartDom = this.$refs.revenueChart
      if (!chartDom) return
      const myChart = echarts.init(chartDom)
      this.chartInstances.revenueChart = myChart
      
      const dates = data.map(item => item.date.substring(5)) // 只显示月-日
      const revenues = data.map(item => parseFloat(item.revenue || 0))
      
      const option = {
        tooltip: {
          trigger: 'axis',
          formatter: '{b}<br/>收入: ¥{c}'
        },
        xAxis: {
          type: 'category',
          data: dates
        },
        yAxis: {
          type: 'value',
          axisLabel: {
            formatter: '¥{value}'
          }
        },
        series: [{
          data: revenues,
          type: 'line',
          smooth: true,
          areaStyle: {},
          itemStyle: {
            color: '#409EFF'
          }
        }]
      }
      myChart.setOption(option)
    },
    async initStationUsageChart(data) {
      const chartDom = this.$refs.stationUsageChart
      if (!chartDom) return
      
      // 获取充电桩名称
      const stationIds = data.map(item => item.stationId)
      let stationMap = {}
      if (stationIds.length > 0) {
        const res = await this.$http.post('/chargingStation/query_by_ids', { ids: stationIds })
        if (res.data.code === 200) {
          res.data.data.forEach(station => {
            stationMap[station.id] = station.stationName
          })
        }
      }
      
      const myChart = echarts.init(chartDom)
      this.chartInstances.stationUsageChart = myChart
      
      const stationNames = data.map(item => stationMap[item.stationId] || `充电桩${item.stationId}`)
      const counts = data.map(item => item.count)
      
      const option = {
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'shadow'
          }
        },
        xAxis: {
          type: 'category',
          data: stationNames,
          axisLabel: {
            rotate: 45
          }
        },
        yAxis: {
          type: 'value'
        },
        series: [{
          data: counts,
          type: 'bar',
          itemStyle: {
            color: '#67C23A'
          }
        }]
      }
      myChart.setOption(option)
    },
    initReservationStatusChart(data) {
      const chartDom = this.$refs.reservationStatusChart
      if (!chartDom) return
      const myChart = echarts.init(chartDom)
      this.chartInstances.reservationStatusChart = myChart
      
      const option = {
        tooltip: {
          trigger: 'item',
          formatter: '{a} <br/>{b}: {c} ({d}%)'
        },
        legend: {
          orient: 'vertical',
          left: 'left'
        },
        series: [{
          name: '预约状态',
          type: 'pie',
          radius: '50%',
          data: [
            { value: data.reserved || 0, name: '已预约' },
            { value: data.charging || 0, name: '充电中' },
            { value: data.completed || 0, name: '已完成' },
            { value: data.cancelled || 0, name: '已取消' }
          ],
          emphasis: {
            itemStyle: {
              shadowBlur: 10,
              shadowOffsetX: 0,
              shadowColor: 'rgba(0, 0, 0, 0.5)'
            }
          }
        }]
      }
      myChart.setOption(option)
    },
    initCostChart(data) {
      const chartDom = this.$refs.costChart
      if (!chartDom) return
      const myChart = echarts.init(chartDom)
      this.chartInstances.costChart = myChart
      
      const dates = data.map(item => item.date.substring(5))
      const costs = data.map(item => parseFloat(item.cost || 0))
      
      const option = {
        tooltip: {
          trigger: 'axis',
          formatter: '{b}<br/>消费: ¥{c}'
        },
        xAxis: {
          type: 'category',
          data: dates
        },
        yAxis: {
          type: 'value',
          axisLabel: {
            formatter: '¥{value}'
          }
        },
        series: [{
          data: costs,
          type: 'line',
          smooth: true,
          areaStyle: {},
          itemStyle: {
            color: '#E6A23C'
          }
        }]
      }
      myChart.setOption(option)
    },
    initChargingByMonthChart(data) {
      const chartDom = this.$refs.chargingByMonthChart
      if (!chartDom) return
      const myChart = echarts.init(chartDom)
      this.chartInstances.chargingByMonthChart = myChart
      
      const months = data.map(item => item.month)
      const counts = data.map(item => item.count)
      
      const option = {
        tooltip: {
          trigger: 'axis',
          formatter: '{b}<br/>充电次数: {c}次'
        },
        xAxis: {
          type: 'category',
          data: months
        },
        yAxis: {
          type: 'value'
        },
        series: [{
          data: counts,
          type: 'bar',
          itemStyle: {
            color: '#409EFF'
          }
        }]
      }
      myChart.setOption(option)
    },
    async initStationDistributionChart(data) {
      const chartDom = this.$refs.stationDistributionChart
      if (!chartDom) return
      
      // 获取充电桩名称
      const stationIds = data.map(item => item.stationId)
      let stationMap = {}
      if (stationIds.length > 0) {
        const res = await this.$http.post('/chargingStation/query_by_ids', { ids: stationIds })
        if (res.data.code === 200) {
          res.data.data.forEach(station => {
            stationMap[station.id] = station.stationName
          })
        }
      }
      
      const myChart = echarts.init(chartDom)
      this.chartInstances.stationDistributionChart = myChart
      
      const chartData = data.map(item => ({
        value: item.count,
        name: stationMap[item.stationId] || `充电桩${item.stationId}`
      }))
      
      const option = {
        tooltip: {
          trigger: 'item',
          formatter: '{a} <br/>{b}: {c}次 ({d}%)'
        },
        legend: {
          orient: 'vertical',
          left: 'left'
        },
        series: [{
          name: '充电桩使用',
          type: 'pie',
          radius: '50%',
          data: chartData,
          emphasis: {
            itemStyle: {
              shadowBlur: 10,
              shadowOffsetX: 0,
              shadowColor: 'rgba(0, 0, 0, 0.5)'
            }
          }
        }]
      }
      myChart.setOption(option)
    },
    handleResize() {
      // 窗口大小变化时，调整所有图表大小
      Object.values(this.chartInstances).forEach(chart => {
        if (chart) {
          chart.resize()
        }
      })
    }
  }
}
</script>

<style scoped>
.dashboard {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.dashboard h2 {
  margin-bottom: 20px;
  color: #303133;
}

.statistics-row {
  margin-top: 20px;
}

.stat-card {
  cursor: pointer;
  transition: all 0.3s;
}

.stat-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.stat-content {
  display: flex;
  align-items: center;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 28px;
}

.stat-info {
  margin-left: 20px;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 5px;
}

.user-stations-section {
  margin-top: 30px;
}

.card-header {
  font-weight: bold;
  font-size: 16px;
}

.empty-tip {
  text-align: center;
  color: #909399;
  padding: 20px;
}

.charts-section {
  margin-top: 30px;
}
</style>

