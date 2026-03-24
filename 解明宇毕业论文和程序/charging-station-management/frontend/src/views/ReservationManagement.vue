<template>
  <div class="reservation-management">
    <h2>预约管理</h2>
    <el-row :gutter="20" class="toolbar">
      <el-col :span="6">
        <el-button type="primary" @click="handleAdd">新增预约</el-button>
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
      <el-table-column prop="status" label="状态" align="center">
        <template slot-scope="scope">
          <el-tag :type="getStatusType(scope.row.status)">
            {{ getStatusText(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="280">
        <template slot-scope="scope">
          <el-button v-if="userType === 2" type="text" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button 
            v-if="canChangeStatus(scope.row)" 
            type="text" 
            @click="handleChangeStatus(scope.row)">
            修改状态
          </el-button>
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

    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="600px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="用户" v-if="userType === 2">
          <el-select v-model="form.userId" placeholder="请选择用户" style="width: 100%;" filterable>
            <el-option
              v-for="user in allUsers"
              :key="user.id"
              :label="`${user.name || user.username} (${user.username})`"
              :value="user.id">
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="用户" v-else>
          <el-input :value="currentUserName" disabled></el-input>
        </el-form-item>
        <el-form-item label="充电桩">
          <el-select v-model="form.stationId" placeholder="请选择充电桩" style="width: 100%;" filterable>
            <el-option-group v-if="userType === 1 && recentStations.length > 0" label="最近使用">
              <el-option
                v-for="station in recentStations"
                :key="station.id"
                :label="`${station.stationName} (${station.location})`"
                :value="station.id">
              </el-option>
            </el-option-group>
            <el-option-group v-if="userType === 1 && mostUsedStations.length > 0" label="最常使用">
              <el-option
                v-for="station in mostUsedStations"
                :key="station.id"
                :label="`${station.stationName} (${station.location}) - 使用${station.usageCount}次`"
                :value="station.id">
              </el-option>
            </el-option-group>
            <el-option-group label="所有充电桩">
              <el-option
                v-for="station in allStations"
                :key="station.id"
                :label="`${station.stationName} (${station.location})`"
                :value="station.id">
              </el-option>
            </el-option-group>
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker v-model="form.startTime" type="datetime" style="width: 100%;"></el-date-picker>
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="form.endTime" type="datetime" style="width: 100%;"></el-date-picker>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%;">
            <el-option label="已预约" :value="1"></el-option>
            <el-option label="充电中" :value="2"></el-option>
            <el-option label="已完成" :value="3"></el-option>
            <el-option label="已取消" :value="4"></el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </div>
    </el-dialog>

    <!-- 修改状态对话框 -->
    <el-dialog title="修改预约状态" :visible.sync="statusDialogVisible" width="500px">
      <el-form :model="statusForm" label-width="120px">
        <el-form-item label="当前状态">
          <el-tag :type="getStatusType(statusForm.oldStatus)">
            {{ getStatusText(statusForm.oldStatus) }}
          </el-tag>
        </el-form-item>
        <el-form-item label="修改为">
          <el-select 
            v-model="statusForm.newStatus" 
            placeholder="请选择新状态" 
            style="width: 100%;"
            clearable
            filterable>
            <el-option
              v-for="option in getAvailableStatusOptions(statusForm.oldStatus)"
              :key="'status-' + option.value"
              :label="option.label"
              :value="option.value">
              <span>{{ option.label }}</span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item v-if="statusForm.newStatus" label="新状态预览">
          <el-tag :type="getStatusType(statusForm.newStatus)">
            {{ getStatusText(statusForm.newStatus) }}
          </el-tag>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="statusDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmStatusChange">确定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'ReservationManagement',
  data() {
    return {
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      dialogVisible: false,
      dialogTitle: '新增预约',
      form: {},
      userId: null,
      userType: 1,
      queryType: '', // 查询类型：recent-最近使用，most-最常使用，空-全部
      recentStations: [], // 最近使用的充电桩
      mostUsedStations: [], // 最常使用的充电桩
      allStations: [], // 所有充电桩
      allUsers: [], // 所有用户（管理员用）
      userMap: {}, // 用户ID到用户对象的映射
      stationMap: {}, // 充电桩ID到充电桩对象的映射
      statusDialogVisible: false, // 状态修改对话框显示状态
      statusForm: {
        id: null,
        oldStatus: null,
        newStatus: null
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
    // 加载充电桩列表
    this.loadStations()
    // 管理员加载用户列表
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
        // 普通用户需要传递userId和userType
        if (this.userType === 1 && this.userId) {
          params.userId = this.userId
          params.userType = this.userType
          params.queryType = this.queryType
        }
        const res = await this.$http.post('/reservation/query_page', params)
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
    async loadStations() {
      try {
        // 加载所有可用充电桩（管理员加载所有，普通用户加载可用的）
        const res = await this.$http.post(this.userType === 2 ? '/chargingStation/query_page' : '/chargingStation/query_available', {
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
        
        // 加载最近使用的充电桩
        if (this.userId) {
          const recentRes = await this.$http.post('/chargingRecord/query_recent', {
            userId: this.userId,
            limit: 10
          })
          if (recentRes.data.code === 200 && recentRes.data.data.records) {
            const records = recentRes.data.data.records
            const stationIds = [...new Set(records.map(r => r.stationId).filter(id => id != null))]
            if (stationIds.length > 0) {
              const stationRes = await this.$http.post('/chargingStation/query_by_ids', {
                ids: stationIds
              })
              if (stationRes.data.code === 200) {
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
          
          // 加载最常使用的充电桩
          const mostRes = await this.$http.post('/chargingRecord/query_most_used', {
            userId: this.userId,
            limit: 5
          })
          if (mostRes.data.code === 200 && mostRes.data.data.records) {
            const records = mostRes.data.data.records
            const stationIds = records.map(r => r.stationId).filter(id => id != null)
            if (stationIds.length > 0) {
              const stationRes = await this.$http.post('/chargingStation/query_by_ids', {
                ids: stationIds
              })
              if (stationRes.data.code === 200) {
                const stationMap = {}
                stationRes.data.data.forEach(station => {
                  stationMap[station.id] = station
                })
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
        }
      } catch (error) {
        console.error('加载充电桩列表失败', error)
      }
    },
    handleAdd() {
      this.dialogTitle = '新增预约'
      this.form = {
        userId: this.userId, // 自动填充当前用户ID
        status: 1
      }
      this.dialogVisible = true
    },
    async handleEdit(row) {
      this.dialogTitle = '编辑预约'
      this.form = { ...row }
      // 确保用户和充电桩信息已加载
      if (row.userId && !this.userMap[row.userId]) {
        await this.loadUsersByIds([row.userId])
      }
      if (row.stationId && !this.stationMap[row.stationId]) {
        await this.loadStationsByIds([row.stationId])
      }
      this.dialogVisible = true
    },
    async handleSave() {
      try {
        const res = await this.$http.post('/reservation/save', this.form)
        if (res.data.code === 200) {
          this.$message.success('保存成功')
          this.dialogVisible = false
          this.loadData()
        } else {
          this.$message.error(res.data.message || '保存失败')
        }
      } catch (error) {
        this.$message.error('保存失败')
      }
    },
    handleDelete(row) {
      this.$confirm('确定要删除该预约吗？', '提示', {
        type: 'warning'
      }).then(async () => {
        try {
          const res = await this.$http.post('/reservation/delete_by_id', { id: row.id })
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
      const map = { 1: 'info', 2: 'warning', 3: 'success', 4: 'danger' }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = { 1: '已预约', 2: '充电中', 3: '已完成', 4: '已取消' }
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
    canChangeStatus(row) {
      // 管理员可以修改所有状态
      if (this.userType === 2) {
        return true
      }
      // 普通用户只能修改自己的预约状态
      if (row.userId !== this.userId) {
        return false
      }
      // 普通用户不能修改已完成和已取消的状态
      if (row.status === 3 || row.status === 4) {
        return false
      }
      return true
    },
    handleChangeStatus(row) {
      // 普通用户只能修改自己的预约状态
      if (this.userType === 1 && row.userId !== this.userId) {
        this.$message.warning('您只能修改自己的预约状态')
        return
      }
      // 获取可用选项，默认选择第一个可用选项（如果不是当前状态）
      const availableOptions = this.getAvailableStatusOptions(row.status)
      let defaultStatus = row.status
      if (availableOptions.length > 0) {
        // 如果当前状态不在可用选项中，选择第一个可用选项
        const currentInOptions = availableOptions.find(opt => opt.value === row.status)
        if (!currentInOptions && availableOptions.length > 0) {
          defaultStatus = availableOptions[0].value
        }
      }
      this.statusForm = {
        id: row.id,
        oldStatus: row.status,
        newStatus: defaultStatus
      }
      this.statusDialogVisible = true
    },
    getAvailableStatusOptions(currentStatus) {
      // 根据当前状态和用户类型返回可用的状态选项
      const options = []
      
      if (this.userType === 2) {
        // 管理员可以修改为所有状态
        options.push(
          { label: '已预约', value: 1 },
          { label: '充电中', value: 2 },
          { label: '已完成', value: 3 },
          { label: '已取消', value: 4 }
        )
      } else {
        // 普通用户的状态流转规则
        if (currentStatus === 1) {
          // 已预约 -> 可以改为：充电中、已取消
          options.push(
            { label: '充电中', value: 2 },
            { label: '已取消', value: 4 }
          )
        } else if (currentStatus === 2) {
          // 充电中 -> 可以改为：已完成、已取消
          options.push(
            { label: '已完成', value: 3 },
            { label: '已取消', value: 4 }
          )
        } else if (currentStatus === 3) {
          // 已完成 -> 不能再修改
          options.push({ label: '已完成', value: 3 })
        } else if (currentStatus === 4) {
          // 已取消 -> 不能再修改
          options.push({ label: '已取消', value: 4 })
        }
      }
      
      return options
    },
    async confirmStatusChange() {
      if (!this.statusForm.newStatus) {
        this.$message.warning('请选择新状态')
        return
      }
      
      if (this.statusForm.oldStatus === this.statusForm.newStatus) {
        this.$message.warning('状态未发生变化')
        return
      }
      
      try {
        // 获取预约记录
        const res = await this.$http.post('/reservation/select_by_id', { id: this.statusForm.id })
        if (res.data.code === 200) {
          const reservation = res.data.data
          reservation.status = this.statusForm.newStatus
          
          // 保存状态修改
          const saveRes = await this.$http.post('/reservation/save', reservation)
          if (saveRes.data.code === 200) {
            this.$message.success('状态修改成功')
            this.statusDialogVisible = false
            this.loadData()
          } else {
            this.$message.error(saveRes.data.message || '状态修改失败')
          }
        } else {
          this.$message.error('获取预约信息失败')
        }
      } catch (error) {
        this.$message.error('状态修改失败')
      }
    }
  }
}
</script>

<style scoped>
.reservation-management {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.reservation-management h2 {
  margin-bottom: 20px;
  color: #303133;
}

.toolbar {
  margin-bottom: 20px;
}
</style>

