<template>
  <div class="layout-container">
    <el-container>
      <el-header>
        <div class="header-content">
          <h2>充电桩管理系统</h2>
          <div class="user-info">
            <span v-if="userType === 1 && userBalance !== null" class="balance-info">
              余额: <span style="color: #67C23A; font-weight: bold;">¥{{ userBalance.toFixed(2) }}</span>
            </span>
            <el-dropdown @command="handleUserCommand">
              <span class="user-dropdown">
                <i class="el-icon-user-solid"></i>
                <span>{{ userName }}</span>
                <i class="el-icon-arrow-down"></i>
              </span>
              <el-dropdown-menu slot="dropdown">
                <el-dropdown-item command="profile">
                  <i class="el-icon-user"></i> 个人中心
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <i class="el-icon-switch-button"></i> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </el-dropdown>
          </div>
        </div>
      </el-header>
      <el-container>
        <el-aside width="200px">
          <el-menu
            :default-active="activeMenu"
            router
            :key="activeMenu"
            class="sidebar-menu">
            <el-menu-item index="/dashboard">
              <i class="el-icon-s-home"></i>
              <span>首页</span>
            </el-menu-item>
            <el-menu-item index="/station" v-if="userType === 2">
              <i class="el-icon-s-platform"></i>
              <span>充电桩管理</span>
            </el-menu-item>
            <el-menu-item index="/reservation">
              <i class="el-icon-date"></i>
              <span>预约管理</span>
            </el-menu-item>
            <el-menu-item index="/charging-record">
              <i class="el-icon-document"></i>
              <span>充电记录</span>
            </el-menu-item>
            <el-menu-item index="/bill">
              <i class="el-icon-money"></i>
              <span>账单管理</span>
            </el-menu-item>
            <el-menu-item index="/user" v-if="userType === 2">
              <i class="el-icon-user"></i>
              <span>用户管理</span>
            </el-menu-item>
            <el-menu-item index="/coupon" v-if="userType === 2">
              <i class="el-icon-tickets"></i>
              <span>优惠券管理</span>
            </el-menu-item>
            <el-menu-item index="/coupon-center" v-if="userType === 1">
              <i class="el-icon-present"></i>
              <span>优惠券中心</span>
            </el-menu-item>
          </el-menu>
        </el-aside>
        <el-main>
          <router-view/>
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script>
export default {
  name: 'Layout',
  data() {
    return {
      userName: '',
      userType: 1,
      userBalance: null
    }
  },
  computed: {
    activeMenu() {
      // 确保菜单高亮正确匹配路由路径
      const path = this.$route.path
      // 返回完整路径，确保与菜单index匹配
      return path
    }
  },
  mounted() {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    this.userName = user.name || user.username || ''
    this.userType = user.userType || 1
    this.userBalance = user.balance != null ? parseFloat(user.balance) : null
    // 如果是普通用户，刷新余额
    if (this.userType === 1 && user.id) {
      this.refreshBalance()
    }
    // 监听余额更新事件
    this.$root.$on('balance-updated', (balance) => {
      this.userBalance = parseFloat(balance || 0)
    })
  },
  beforeDestroy() {
    // 移除事件监听
    this.$root.$off('balance-updated')
  },
  methods: {
    handleUserCommand(command) {
      if (command === 'logout') {
        this.logout()
      } else if (command === 'profile') {
        this.$router.push('/profile')
      }
    },
    async refreshBalance() {
      try {
        const user = JSON.parse(localStorage.getItem('user') || '{}')
        if (user.id) {
          const res = await this.$http.post('/wallet/get_balance', { userId: user.id })
          if (res.data.code === 200) {
            this.userBalance = parseFloat(res.data.data.balance || 0)
            // 更新localStorage
            user.balance = res.data.data.balance
            localStorage.setItem('user', JSON.stringify(user))
          }
        }
      } catch (error) {
        console.error('刷新余额失败', error)
      }
    },
    logout() {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      this.$router.push('/login')
    }
  },
  watch: {
    // 监听路由变化，如果从账单管理页面返回，刷新余额
    '$route'(to, from) {
      if (from.path === '/bill' && this.userType === 1) {
        this.refreshBalance()
      }
    }
  }
}
</script>

<style scoped>
.layout-container {
  width: 100%;
  height: 100vh;
}

.el-header {
  background-color: #409EFF;
  color: #fff;
  padding: 0;
  height: 60px !important;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  height: 100%;
}

.header-content h2 {
  margin: 0;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 15px;
}

.user-info span {
  color: #fff;
}

.user-info .el-button {
  color: #fff;
}

.user-info .el-button:hover {
  color: #e6f7ff;
}

.user-dropdown {
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 5px 10px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.user-dropdown:hover {
  background-color: rgba(255, 255, 255, 0.1);
}

.balance-info {
  color: #fff;
  margin-right: 15px;
  font-size: 14px;
}

.el-aside {
  height: calc(100vh - 60px);
  background-color: #fff;
}

.sidebar-menu {
  height: 100%;
  border-right: 1px solid #e6e6e6;
}

.el-main {
  background-color: #f5f5f5;
  padding: 20px;
  height: calc(100vh - 60px);
  overflow-y: auto;
}
</style>

