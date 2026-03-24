<template>
  <div class="station-management">
    <h2>充电桩管理</h2>
    <el-row :gutter="20" class="toolbar">
      <el-col :span="6">
        <el-button type="primary" @click="handleAdd">新增充电桩</el-button>
      </el-col>
    </el-row>
    <el-table :data="tableData" border stripe style="margin-top: 20px;">
      <el-table-column prop="stationNo" label="充电桩编号" align="center"></el-table-column>
      <el-table-column prop="stationName" label="充电桩名称" align="center"></el-table-column>
      <el-table-column prop="location" label="位置" align="center"></el-table-column>
      <el-table-column prop="stationType" label="类型" align="center">
        <template slot-scope="scope">
          {{ scope.row.stationType === 1 ? '慢充' : '快充' }}
        </template>
      </el-table-column>
      <el-table-column prop="power" label="功率(kW)" align="center"></el-table-column>
      <el-table-column prop="price" label="单价(元/kWh)" align="center"></el-table-column>
      <el-table-column prop="status" label="状态" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
            {{ scope.row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="currentStatus" label="当前状态" align="center">
        <template slot-scope="scope">
          <el-tag :type="getCurrentStatusType(scope.row.currentStatus)">
            {{ getCurrentStatusText(scope.row.currentStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center">
        <template slot-scope="scope">
          <el-button type="text" @click="handleEdit(scope.row)">编辑</el-button>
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
        <el-form-item label="充电桩编号">
          <el-input v-model="form.stationNo"></el-input>
        </el-form-item>
        <el-form-item label="充电桩名称">
          <el-input v-model="form.stationName"></el-input>
        </el-form-item>
        <el-form-item label="位置">
          <el-input v-model="form.location"></el-input>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.stationType" style="width: 100%;">
            <el-option label="慢充" :value="1"></el-option>
            <el-option label="快充" :value="2"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="功率(kW)">
          <el-input v-model="form.power" type="number"></el-input>
        </el-form-item>
        <el-form-item label="单价(元/kWh)">
          <el-input v-model="form.price" type="number"></el-input>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%;">
            <el-option label="启用" :value="1"></el-option>
            <el-option label="禁用" :value="0"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="当前状态">
          <el-select v-model="form.currentStatus" style="width: 100%;">
            <el-option label="空闲" :value="1"></el-option>
            <el-option label="充电中" :value="2"></el-option>
            <el-option label="故障" :value="3"></el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'StationManagement',
  data() {
    return {
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      dialogVisible: false,
      dialogTitle: '新增充电桩',
      form: {},
      userType: 1
    }
  },
  mounted() {
    // 检查用户权限
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    this.userType = user.userType || 1
    if (this.userType !== 2) {
      // 普通用户无权访问，重定向到首页
      this.$message.warning('您没有权限访问此页面')
      this.$router.push('/dashboard')
      return
    }
    this.loadData()
  },
  methods: {
    async loadData() {
      try {
        const res = await this.$http.post('/chargingStation/query_page', {
          current: this.currentPage,
          size: this.pageSize
        })
        if (res.data.code === 200) {
          this.tableData = res.data.data.records
          this.total = res.data.data.total
        }
      } catch (error) {
        this.$message.error('加载数据失败')
      }
    },
    handleAdd() {
      this.dialogTitle = '新增充电桩'
      this.form = {
        stationType: 1,
        status: 1,
        currentStatus: 1
      }
      this.dialogVisible = true
    },
    handleEdit(row) {
      this.dialogTitle = '编辑充电桩'
      this.form = { ...row }
      this.dialogVisible = true
    },
    async handleSave() {
      try {
        const res = await this.$http.post('/chargingStation/save', this.form)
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
      this.$confirm('确定要删除该充电桩吗？', '提示', {
        type: 'warning'
      }).then(async () => {
        try {
          const res = await this.$http.post('/chargingStation/delete_by_id', { id: row.id })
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
    getCurrentStatusType(status) {
      const map = { 1: 'success', 2: 'warning', 3: 'danger' }
      return map[status] || 'info'
    },
    getCurrentStatusText(status) {
      const map = { 1: '空闲', 2: '充电中', 3: '故障' }
      return map[status] || '未知'
    }
  }
}
</script>

<style scoped>
.station-management {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.station-management h2 {
  margin-bottom: 20px;
  color: #303133;
}

.toolbar {
  margin-bottom: 20px;
}
</style>

