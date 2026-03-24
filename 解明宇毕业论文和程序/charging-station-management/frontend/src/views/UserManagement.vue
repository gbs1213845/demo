<template>
  <div class="user-management">
    <h2>用户管理</h2>
    <el-row :gutter="20" class="toolbar">
      <el-col :span="6">
        <el-button type="primary" @click="handleAdd">新增用户</el-button>
      </el-col>
    </el-row>
    <el-table :data="tableData" border stripe style="margin-top: 20px;">
      <el-table-column prop="username" label="用户名" align="center"></el-table-column>
      <el-table-column prop="name" label="姓名" align="center"></el-table-column>
      <el-table-column prop="phone" label="手机号" align="center"></el-table-column>
      <el-table-column prop="email" label="邮箱" align="center"></el-table-column>
      <el-table-column prop="userType" label="用户类型" align="center">
        <template slot-scope="scope">
          {{ scope.row.userType === 1 ? '普通用户' : '管理员' }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
            {{ scope.row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="balance" label="钱包余额" align="center" v-if="userType === 2">
        <template slot-scope="scope">
          <span style="color: #67C23A; font-weight: bold;">
            ¥{{ (scope.row.balance || 0).toFixed(2) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="200">
        <template slot-scope="scope">
          <el-button type="text" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button 
            v-if="scope.row.userType === 1" 
            type="text" 
            style="color: #67C23A;"
            @click="handleRecharge(scope.row)">
            充值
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
        <el-form-item label="用户名">
          <el-input v-model="form.username"></el-input>
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password"></el-input>
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.name"></el-input>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone"></el-input>
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email"></el-input>
        </el-form-item>
        <el-form-item label="用户类型">
          <el-select v-model="form.userType" style="width: 100%;">
            <el-option label="普通用户" :value="1"></el-option>
            <el-option label="管理员" :value="2"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%;">
            <el-option label="启用" :value="1"></el-option>
            <el-option label="禁用" :value="0"></el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </div>
    </el-dialog>

    <!-- 充值对话框 -->
    <el-dialog title="用户充值" :visible.sync="rechargeDialogVisible" width="500px">
      <el-form :model="rechargeForm" label-width="120px">
        <el-form-item label="充值金额">
          <el-input-number 
            v-model="rechargeForm.amount" 
            :min="0.01" 
            :precision="2" 
            :step="10"
            style="width: 100%;"
            placeholder="请输入充值金额">
          </el-input-number>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="rechargeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmRecharge">确认充值</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'UserManagement',
  data() {
    return {
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      dialogVisible: false,
      dialogTitle: '新增用户',
      form: {},
      userType: 1,
      rechargeDialogVisible: false,
      rechargeForm: {
        userId: null,
        amount: ''
      }
    }
  },
  mounted() {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    this.userType = user.userType || 1
    this.loadData()
  },
  methods: {
    async loadData() {
      try {
        const res = await this.$http.post('/user/query_page', {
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
      this.dialogTitle = '新增用户'
      this.form = {
        userType: 1,
        status: 1
      }
      this.dialogVisible = true
    },
    handleEdit(row) {
      this.dialogTitle = '编辑用户'
      this.form = { ...row }
      this.dialogVisible = true
    },
    async handleSave() {
      try {
        const res = await this.$http.post('/user/save', this.form)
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
      this.$confirm('确定要删除该用户吗？', '提示', {
        type: 'warning'
      }).then(async () => {
        try {
          const res = await this.$http.post('/user/delete_by_id', { id: row.id })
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
    handleRecharge(row) {
      this.rechargeForm.userId = row.id
      this.rechargeForm.amount = ''
      this.rechargeDialogVisible = true
    },
    async confirmRecharge() {
      if (!this.rechargeForm.amount || parseFloat(this.rechargeForm.amount) <= 0) {
        this.$message.warning('请输入有效的充值金额')
        return
      }
      try {
        const res = await this.$http.post('/wallet/recharge', {
          userId: this.rechargeForm.userId,
          amount: parseFloat(this.rechargeForm.amount)
        })
        if (res.data.code === 200) {
          this.$message.success('充值成功')
          this.rechargeDialogVisible = false
          this.loadData()
          // 如果充值的是当前登录用户，触发余额更新事件
          const currentUser = JSON.parse(localStorage.getItem('user') || '{}')
          if (currentUser.id === this.rechargeForm.userId && currentUser.userType === 1) {
            // 获取更新后的余额并触发事件
            try {
              const balanceRes = await this.$http.post('/wallet/get_balance', { userId: this.rechargeForm.userId })
              if (balanceRes.data.code === 200) {
                const user = JSON.parse(localStorage.getItem('user') || '{}')
                user.balance = balanceRes.data.data.balance
                localStorage.setItem('user', JSON.stringify(user))
                // 触发全局事件，通知Layout组件刷新余额
                this.$root.$emit('balance-updated', balanceRes.data.data.balance)
              }
            } catch (error) {
              console.error('获取余额失败', error)
            }
          }
        } else {
          this.$message.error(res.data.message || '充值失败')
        }
      } catch (error) {
        this.$message.error('充值失败')
      }
    }
  }
}
</script>

<style scoped>
.user-management {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.user-management h2 {
  margin-bottom: 20px;
  color: #303133;
}

.toolbar {
  margin-bottom: 20px;
}
</style>

