<template>
  <div class="profile">
    <h2>个人中心</h2>
    <el-card>
      <el-form :model="userForm" label-width="120px" style="max-width: 600px;">
        <el-form-item label="用户名">
          <el-input v-model="userForm.username" disabled></el-input>
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="userForm.name"></el-input>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="userForm.phone"></el-input>
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="userForm.email"></el-input>
        </el-form-item>
        <el-form-item label="用户类型">
          <el-tag :type="userForm.userType === 2 ? 'danger' : 'success'">
            {{ userForm.userType === 2 ? '管理员' : '普通用户' }}
          </el-tag>
        </el-form-item>
        <el-form-item label="状态">
          <el-tag :type="userForm.status === 1 ? 'success' : 'danger'">
            {{ userForm.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </el-form-item>
        <el-form-item label="钱包余额" v-if="userForm.userType === 1">
          <el-tag type="success" style="font-size: 18px; padding: 5px 15px;">
            ¥{{ (userForm.balance || 0).toFixed(2) }}
          </el-tag>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSave">保存修改</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script>
export default {
  name: 'Profile',
  data() {
    return {
      userForm: {}
    }
  },
  mounted() {
    this.loadUserInfo()
  },
  methods: {
    async loadUserInfo() {
      const user = JSON.parse(localStorage.getItem('user') || '{}')
      this.userForm = { ...user }
      // 如果是普通用户，刷新余额
      if (user.userType === 1 && user.id) {
        await this.refreshBalance()
      }
    },
    async refreshBalance() {
      try {
        const res = await this.$http.post('/wallet/get_balance', { userId: this.userForm.id })
        if (res.data.code === 200) {
          this.userForm.balance = res.data.data.balance
          // 更新localStorage
          const user = JSON.parse(localStorage.getItem('user') || '{}')
          user.balance = res.data.data.balance
          localStorage.setItem('user', JSON.stringify(user))
          // 触发全局事件，通知Layout组件刷新余额
          this.$root.$emit('balance-updated', res.data.data.balance)
        }
      } catch (error) {
        console.error('刷新余额失败', error)
      }
    },
    async handleSave() {
      try {
        const res = await this.$http.post('/user/save', this.userForm)
        if (res.data.code === 200) {
          this.$message.success('保存成功')
          // 更新localStorage中的用户信息
          localStorage.setItem('user', JSON.stringify(this.userForm))
          // 触发Layout更新用户名
          this.$router.go(0)
        } else {
          this.$message.error(res.data.message || '保存失败')
        }
      } catch (error) {
        this.$message.error('保存失败')
      }
    },
    handleReset() {
      this.loadUserInfo()
    }
  }
}
</script>

<style scoped>
.profile {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.profile h2 {
  margin-bottom: 20px;
  color: #303133;
}
</style>

