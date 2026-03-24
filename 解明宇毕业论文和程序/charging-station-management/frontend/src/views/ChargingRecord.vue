<template>
  <div class="charging-record">
    <h2>充电记录</h2>
    <el-row :gutter="20" class="toolbar">
      <el-col :span="6">
        <el-button type="success" @click="handleSimulate">模拟充电记录</el-button>
      </el-col>
      <el-col :span="12" v-if="userType === 1">
        <el-radio-group v-model="queryType" @change="handleQueryTypeChange">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="recent">最近使用</el-radio-button>
          <el-radio-button label="most">最常使用</el-radio-button>
        </el-radio-group>
      </el-col>
    </el-row>
    <el-table :data="tableData" border stripe style="margin-top: 20px;">
      <el-table-column label="用户" align="center">
        <template slot-scope="scope">
          {{ getUserName(scope.row.userId) }}
        </template>
      </el-table-column>
      <el-table-column label="充电桩" align="center">
        <template slot-scope="scope">
          {{ getStationName(scope.row.stationId) }}
        </template>
      </el-table-column>
      <el-table-column prop="startTime" label="开始时间" align="center"></el-table-column>
      <el-table-column prop="endTime" label="结束时间" align="center"></el-table-column>
      <el-table-column prop="duration" label="时长(分钟)" align="center"></el-table-column>
      <el-table-column prop="chargingAmount" label="充电量(kWh)" align="center"></el-table-column>
      <el-table-column prop="price" label="单价(元/kWh)" align="center"></el-table-column>
      <el-table-column prop="totalCost" label="总费用(元)" align="center"></el-table-column>
      <el-table-column prop="status" label="状态" align="center">
        <template slot-scope="scope">
          <el-tag :type="getStatusType(scope.row.status)">
            {{ getStatusText(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center">
        <template slot-scope="scope">
          <el-button type="text" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      @current-change="handlePageChange"
      :current-page="currentPage"
      :page-size="pageSize"
      :total="total"
      layout="total, prev, pager, next"
      style="margin-top: 20px; text-align: center;">
      </el-pagination>

    <!-- 模拟充电对话框 -->
    <el-dialog title="模拟充电记录" :visible.sync="simulateDialogVisible" width="500px">
      <el-form :model="simulateForm" label-width="120px">
        <el-form-item label="用户选择" v-if="userType === 2">
          <el-radio-group v-model="simulateForm.userSelectType">
            <el-radio label="random">随机用户</el-radio>
            <el-radio label="select">选择用户</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="userType === 2 && simulateForm.userSelectType === 'select'" label="选择用户">
          <el-select v-model="simulateForm.userId" placeholder="请选择用户" style="width: 100%;" filterable>
            <el-option
              v-for="user in allUsers"
              :key="user.id"
              :label="`${user.name || user.username} (${user.username})`"
              :value="user.id">
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item v-if="userType === 1" label="用户">
          <el-input :value="currentUserName" disabled></el-input>
        </el-form-item>
        <el-form-item label="充电桩选择">
          <el-radio-group v-model="simulateForm.stationSelectType">
            <el-radio label="random">随机充电桩</el-radio>
            <el-radio label="select">选择充电桩</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="simulateForm.stationSelectType === 'select'" label="选择充电桩">
          <el-select v-model="simulateForm.stationId" placeholder="请选择充电桩" style="width: 100%;" filterable>
            <el-option
              v-for="station in allStations"
              :key="station.id"
              :label="`${station.stationName} (${station.location})`"
              :value="station.id">
            </el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="simulateDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmSimulate" :loading="simulating">确定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'ChargingRecord',
  data() {
    return {
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      userId: null,
      userType: 1,
      queryType: '', // 查询类型：recent-最近使用，most-最常使用，空-全部
      userMap: {}, // 用户ID到用户对象的映射
      stationMap: {}, // 充电桩ID到充电桩对象的映射
      allUsers: [], // 所有用户（用于模拟充电）
      allStations: [], // 所有充电桩（用于模拟充电）
      simulateDialogVisible: false, // 模拟充电对话框显示状态
      simulating: false, // 模拟充电进行中
      simulateForm: {
        userSelectType: 'random', // random-随机用户，select-选择用户
        userId: null,
        stationSelectType: 'random', // random-随机充电桩，select-选择充电桩
        stationId: null
      }
    }
  },
  computed: {
    currentUserName() {
      const user = JSON.parse(localStorage.getItem('user') || '{}')
      return user.name || user.username || ''
    }
  },
  mounted() {
    // 获取当前用户信息
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    this.userId = user.id || null
    this.userType = user.userType || 1
    this.loadData()
    // 加载充电桩列表（用于模拟充电）
    this.loadStations()
    // 管理员加载用户列表（用于模拟充电）
    if (this.userType === 2) {
      this.loadUsers()
    }
  },
  methods: {
    async loadData() {
      try {
        const params = {
          current: this.currentPage,
          size: this.pageSize
        }
        // 普通用户需要传递userId和userType进行过滤，管理员不传递这些参数以查看所有数据
        if (this.userType === 1 && this.userId) {
          params.userId = this.userId
          params.userType = this.userType
          // 只有当queryType不为空时才传递
          if (this.queryType && this.queryType !== '') {
            params.queryType = this.queryType
          }
        }
        // 管理员（userType === 2）不传递userId和userType，后端会返回所有用户的数据
        const res = await this.$http.post('/chargingRecord/query_page', params)
        if (res.data.code === 200) {
          const records = res.data.data.records
          // 提取用户ID和充电桩ID列表
          const userIds = [...new Set(records.map(r => r.userId).filter(id => id != null))]
          const stationIds = [...new Set(records.map(r => r.stationId).filter(id => id != null))]
          
          // 批量查询用户和充电桩信息
          if (userIds.length > 0) {
            await this.loadUsersByIds(userIds)
          }
          if (stationIds.length > 0) {
            await this.loadStationsByIds(stationIds)
          }
          
          this.tableData = records
          this.total = res.data.data.total
        }
      } catch (error) {
        this.$message.error('加载数据失败')
      }
    },
    async loadUsers() {
      try {
        const res = await this.$http.post('/user/query_page', {
          current: 1,
          size: 1000
        })
        if (res.data.code === 200) {
          this.allUsers = res.data.data.records || []
          // 构建用户映射
          this.allUsers.forEach(user => {
            this.userMap[user.id] = user
          })
        }
      } catch (error) {
        console.error('加载用户列表失败', error)
      }
    },
    async loadUsersByIds(userIds) {
      try {
        // 如果用户映射中缺少某些用户，则查询
        const missingIds = userIds.filter(id => !this.userMap[id])
        if (missingIds.length > 0) {
          const res = await this.$http.post('/user/query_page', {
            current: 1,
            size: 1000
          })
          if (res.data.code === 200) {
            const users = res.data.data.records || []
            users.forEach(user => {
              this.userMap[user.id] = user
            })
          }
        }
      } catch (error) {
        console.error('加载用户信息失败', error)
      }
    },
    async loadStations() {
      try {
        const res = await this.$http.post('/chargingStation/query_page', {
          current: 1,
          size: 1000
        })
        if (res.data.code === 200) {
          this.allStations = res.data.data.records || []
          // 构建充电桩映射
          this.allStations.forEach(station => {
            this.stationMap[station.id] = station
          })
        }
      } catch (error) {
        console.error('加载充电桩列表失败', error)
      }
    },
    async loadStationsByIds(stationIds) {
      try {
        const res = await this.$http.post('/chargingStation/query_by_ids', {
          ids: stationIds
        })
        if (res.data.code === 200) {
          const stations = res.data.data || []
          stations.forEach(station => {
            this.stationMap[station.id] = station
          })
        }
      } catch (error) {
        console.error('加载充电桩信息失败', error)
      }
    },
    handleQueryTypeChange() {
      this.currentPage = 1
      this.loadData()
    },
    handleDelete(row) {
      this.$confirm('确定要删除该记录吗？', '提示', {
        type: 'warning'
      }).then(async () => {
        try {
          const res = await this.$http.post('/chargingRecord/delete_by_id', { id: row.id })
          if (res.data.code === 200) {
            this.$message.success('删除成功')
            this.loadData()
          } else {
            this.$message.error(res.data.message || '删除失败')
          }
        } catch (error) {
          this.$message.error('删除失败')
        }
      })
    },
    handlePageChange(page) {
      this.currentPage = page
      this.loadData()
    },
    getStatusType(status) {
      const map = { 1: 'warning', 2: 'success', 3: 'danger' }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = { 1: '充电中', 2: '已完成', 3: '已取消' }
      return map[status] || '未知'
    },
    getUserName(userId) {
      if (!userId) return '-'
      const user = this.userMap[userId]
      if (user) {
        return user.name || user.username || `用户${userId}`
      }
      return `用户${userId}`
    },
    getStationName(stationId) {
      if (!stationId) return '-'
      const station = this.stationMap[stationId]
      if (station) {
        return `${station.stationName} (${station.location || ''})`
      }
      return `充电桩${stationId}`
    },
    handleSimulate() {
      // 打开模拟充电对话框
      this.simulateForm = {
        userSelectType: 'random',
        userId: null,
        stationSelectType: 'random',
        stationId: null
      }
      this.simulateDialogVisible = true
    },
    async confirmSimulate() {
      // 验证表单
      if (this.userType === 2 && this.simulateForm.userSelectType === 'select' && !this.simulateForm.userId) {
        this.$message.warning('请选择用户')
        return
      }
      if (this.simulateForm.stationSelectType === 'select' && !this.simulateForm.stationId) {
        this.$message.warning('请选择充电桩')
        return
      }
      
      this.simulating = true
      try {
        // 确定用户ID
        let selectedUserId
        if (this.userType === 1) {
          // 普通用户只能使用自己
          selectedUserId = this.userId
        } else if (this.simulateForm.userSelectType === 'random') {
          // 管理员随机选择用户（排除管理员）
          const normalUsers = this.allUsers.filter(u => u.userType === 1)
          if (normalUsers.length === 0) {
            this.$message.error('没有可用的普通用户')
            this.simulating = false
            return
          }
          const randomIndex = Math.floor(Math.random() * normalUsers.length)
          selectedUserId = normalUsers[randomIndex].id
        } else {
          selectedUserId = this.simulateForm.userId
        }
        
        // 确定充电桩ID
        let selectedStationId
        if (this.simulateForm.stationSelectType === 'random') {
          // 随机选择充电桩
          if (this.allStations.length === 0) {
            this.$message.error('没有可用的充电桩')
            this.simulating = false
            return
          }
          const randomIndex = Math.floor(Math.random() * this.allStations.length)
          selectedStationId = this.allStations[randomIndex].id
        } else {
          selectedStationId = this.simulateForm.stationId
        }
        
        // 获取充电桩价格
        const station = this.stationMap[selectedStationId] || this.allStations.find(s => s.id === selectedStationId)
        const price = station ? parseFloat(station.price) : (Math.random() * 0.6 + 1.2).toFixed(2)
        
        // 生成随机数据
        const randomChargingAmount = (Math.random() * 50 + 10).toFixed(2) // 10-60 随机充电量
        const randomDuration = Math.floor(Math.random() * 180 + 30) // 30-210 随机时长（分钟）
        
        // 先开始充电
        const startRes = await this.$http.post('/chargingRecord/start_charging', {
          userId: selectedUserId,
          stationId: selectedStationId,
          reservationId: null,
          price: parseFloat(price)
        })
        
        if (startRes.data.code === 200) {
          const recordId = startRes.data.data.id
          
          // 模拟等待一段时间后结束充电
          setTimeout(async () => {
            try {
              const endRes = await this.$http.post('/chargingRecord/end_charging', {
                recordId: recordId,
                chargingAmount: parseFloat(randomChargingAmount),
                duration: randomDuration
              })
              
              if (endRes.data.code === 200) {
                const chargingRecord = endRes.data.data
                
                // 创建账单
                try {
                  const billRes = await this.$http.post('/bill/create', {
                    userId: selectedUserId,
                    recordId: recordId,
                    amount: chargingRecord.totalCost
                  })
                  
                  if (billRes.data.code === 200) {
                    this.$message.success('模拟充电记录创建成功，账单已生成')
                    this.simulateDialogVisible = false
                    this.loadData()
                  } else {
                    this.$message.success('充电记录创建成功，但账单创建失败')
                    this.simulateDialogVisible = false
                    this.loadData()
                  }
                } catch (billError) {
                  this.$message.success('充电记录创建成功，但账单创建失败')
                  this.simulateDialogVisible = false
                  this.loadData()
                }
              }
            } catch (error) {
              this.$message.error('结束充电失败')
              this.simulating = false
            }
          }, 1000)
        } else {
          this.$message.error('开始充电失败')
          this.simulating = false
        }
      } catch (error) {
        this.$message.error('模拟充电失败')
        this.simulating = false
      }
    }
  }
}
</script>

<style scoped>
.charging-record {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.charging-record h2 {
  margin-bottom: 20px;
  color: #303133;
}

.toolbar {
  margin-bottom: 20px;
}
</style>

