<template>
  <div class="bill-management">
    <h2>账单管理</h2>
    <el-table :data="tableData" border stripe style="margin-top: 20px;">
      <el-table-column prop="billNo" label="账单编号" align="center"></el-table-column>
      <el-table-column label="用户" align="center">
        <template slot-scope="scope">
          {{ getUserName(scope.row.userId) }}
        </template>
      </el-table-column>
      <el-table-column label="充电记录" align="center">
        <template slot-scope="scope">
          {{ getRecordInfo(scope.row.recordId) }}
        </template>
      </el-table-column>
      <el-table-column prop="amount" label="金额(元)" align="center"></el-table-column>
      <el-table-column prop="discountAmount" label="优惠金额(元)" align="center">
        <template slot-scope="scope">
          <span v-if="scope.row.discountAmount && scope.row.discountAmount > 0" style="color: #67C23A;">
            -¥{{ parseFloat(scope.row.discountAmount || 0).toFixed(2) }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="actualAmount" label="实际支付(元)" align="center">
        <template slot-scope="scope">
          <span style="color: #F56C6C; font-weight: bold;">
            ¥{{ parseFloat(scope.row.actualAmount || scope.row.amount || 0).toFixed(2) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="payMethod" label="支付方式" align="center">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.payMethod === 1" type="success" size="small">
            <i class="el-icon-mobile-phone"></i> 微信支付
          </el-tag>
          <el-tag v-else-if="scope.row.payMethod === 2" type="primary" size="small">
            <i class="el-icon-mobile-phone"></i> 支付宝支付
          </el-tag>
          <el-tag v-else-if="scope.row.payMethod === 3" type="warning" size="small">
            <i class="el-icon-wallet"></i> 余额支付
          </el-tag>
          <span v-else style="color: #909399;">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="payStatus" label="支付状态" align="center">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.payStatus === 2" type="success" size="small">已支付</el-tag>
          <el-tag v-else-if="scope.row.payStatus === 3" type="info" size="small">先付后用</el-tag>
          <el-tag v-else type="warning" size="small">未支付</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="payTime" label="支付时间" align="center"></el-table-column>
      <el-table-column prop="createTime" label="创建时间" align="center"></el-table-column>
      <el-table-column label="操作" align="center" width="150">
        <template slot-scope="scope">
          <el-button v-if="scope.row.payStatus === 1" type="text" @click="handlePay(scope.row)">支付</el-button>
          <el-button type="text" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 支付对话框 -->
    <el-dialog title="支付账单" :visible.sync="payDialogVisible" width="500px" @close="resetPayForm">
      <el-form :model="payForm" label-width="100px">
        <el-form-item label="账单金额">
          <span style="font-size: 18px; color: #F56C6C; font-weight: bold;">¥{{ currentBill.amount }}</span>
        </el-form-item>
        <el-form-item label="支付方式" required>
          <el-radio-group v-model="payForm.payMethod">
            <el-radio :label="1">
              <i class="el-icon-mobile-phone" style="color: #09BB07;"></i> 微信支付
            </el-radio>
            <el-radio :label="2">
              <i class="el-icon-mobile-phone" style="color: #1677FF;"></i> 支付宝支付
            </el-radio>
            <el-radio :label="3">
              <i class="el-icon-wallet" style="color: #E6A23C;"></i> 余额支付
              <span v-if="userBalance !== null" style="margin-left: 10px; color: #909399; font-size: 12px;">
                (余额: ¥{{ userBalance }})
              </span>
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="支付类型" required>
          <el-radio-group v-model="payForm.payType">
            <el-radio :label="2">立即支付</el-radio>
            <el-radio :label="3">先付后用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="优惠券">
          <el-select v-model="payForm.couponId" placeholder="选择优惠券" clearable @change="handleCouponChange" style="width: 100%;">
            <el-option
              v-for="coupon in availableCoupons"
              :key="coupon.id"
              :label="getCouponLabel(coupon)"
              :value="coupon.id">
              <span style="float: left">{{ coupon.couponName }}</span>
              <span style="float: right; color: #F56C6C; margin-left: 10px;">
                {{ getCouponDiscount(coupon) }}
              </span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item v-if="payForm.couponId" label="优惠金额">
          <span style="color: #67C23A; font-weight: bold;">-¥{{ discountAmount.toFixed(2) }}</span>
        </el-form-item>
        <el-form-item label="实际支付">
          <span style="font-size: 20px; color: #F56C6C; font-weight: bold;">¥{{ actualPayAmount.toFixed(2) }}</span>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="payDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmPay" :loading="payLoading">确认支付</el-button>
      </div>
    </el-dialog>
    <el-pagination
      @current-change="handlePageChange"
      :current-page="currentPage"
      :page-size="pageSize"
      :total="total"
      layout="total, prev, pager, next"
      style="margin-top: 20px; text-align: center;">
    </el-pagination>
  </div>
</template>

<script>
export default {
  name: 'BillManagement',
  data() {
    return {
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      userId: null,
      userType: 1,
      userMap: {}, // 用户ID到用户对象的映射
      recordMap: {}, // 充电记录ID到记录对象的映射
      stationMap: {}, // 充电桩ID到充电桩对象的映射
      payDialogVisible: false, // 支付对话框显示状态
      payLoading: false, // 支付加载状态
      currentBill: {}, // 当前支付的账单
      payForm: {
        payMethod: 3, // 默认余额支付
        payType: 2, // 默认立即支付
        couponId: null // 优惠券ID
      },
      availableCoupons: [], // 可用优惠券列表
      discountAmount: 0, // 优惠金额
      userBalance: null // 用户余额
    }
  },
  mounted() {
    // 获取当前用户信息
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    this.userId = user.id || null
    this.userType = user.userType || 1
    this.loadData()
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
        }
        // 管理员（userType === 2）不传递userId和userType，后端会返回所有用户的数据
        const res = await this.$http.post('/bill/query_page', params)
        if (res.data.code === 200) {
          const records = res.data.data.records
          // 提取用户ID和充电记录ID列表
          const userIds = [...new Set(records.map(r => r.userId).filter(id => id != null))]
          const recordIds = [...new Set(records.map(r => r.recordId).filter(id => id != null))]
          
          // 批量查询用户和充电记录信息
          if (userIds.length > 0) {
            await this.loadUsersByIds(userIds)
          }
          if (recordIds.length > 0) {
            await this.loadRecordsByIds(recordIds)
            // 从充电记录中提取充电桩ID并加载充电桩信息
            const stationIds = [...new Set(
              Object.values(this.recordMap)
                .map(r => r.stationId)
                .filter(id => id != null && !this.stationMap[id])
            )]
            if (stationIds.length > 0) {
              await this.loadStationsByIds(stationIds)
            }
          }
          
          this.tableData = records
          this.total = res.data.data.total
        }
      } catch (error) {
        this.$message.error('加载数据失败')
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
    async loadRecordsByIds(recordIds) {
      try {
        // 批量查询充电记录
        for (const recordId of recordIds) {
          if (!this.recordMap[recordId]) {
            try {
              const res = await this.$http.post('/chargingRecord/select_by_id', { id: recordId })
              if (res.data.code === 200 && res.data.data) {
                this.recordMap[recordId] = res.data.data
              }
            } catch (error) {
              console.error(`加载充电记录${recordId}失败`, error)
            }
          }
        }
      } catch (error) {
        console.error('加载充电记录信息失败', error)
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
    async handlePay(row) {
      this.currentBill = row
      this.payForm.payMethod = 3 // 默认余额支付
      this.payForm.payType = 2 // 默认立即支付
      this.payForm.couponId = null
      this.discountAmount = 0
      this.payDialogVisible = true
      
      // 加载用户余额
      if (this.userId) {
        await this.loadUserBalance()
      }
      
      // 加载可用优惠券
      await this.loadAvailableCoupons(row.amount)
    },
    async loadUserBalance() {
      try {
        const res = await this.$http.post('/wallet/get_balance', { userId: this.userId })
        if (res.data.code === 200) {
          this.userBalance = res.data.data.balance
        }
      } catch (error) {
        console.error('加载余额失败', error)
      }
    },
    async loadAvailableCoupons(billAmount) {
      try {
        const res = await this.$http.post('/bill/query_available_coupons', {
          userId: this.userId,
          billAmount: billAmount
        })
        if (res.data.code === 200) {
          this.availableCoupons = res.data.data.coupons || []
        }
      } catch (error) {
        console.error('加载优惠券失败', error)
        this.availableCoupons = []
      }
    },
    handleCouponChange(couponId) {
      if (!couponId) {
        this.discountAmount = 0
        return
      }
      
      const coupon = this.availableCoupons.find(c => c.id === couponId)
      if (!coupon) {
        this.discountAmount = 0
        return
      }
      
      // 计算优惠金额
      if (coupon.couponType === 1) {
        // 满减券
        this.discountAmount = parseFloat(coupon.discountAmount || 0)
      } else if (coupon.couponType === 2) {
        // 折扣券
        const discountRate = parseFloat(coupon.discountRate || 0)
        this.discountAmount = parseFloat(this.currentBill.amount) * discountRate
      }
      
      // 优惠金额不能超过原金额
      if (this.discountAmount > parseFloat(this.currentBill.amount)) {
        this.discountAmount = parseFloat(this.currentBill.amount)
      }
    },
    getCouponLabel(coupon) {
      let label = coupon.couponName
      if (coupon.minAmount) {
        label += ` (满${coupon.minAmount}元可用)`
      }
      return label
    },
    getCouponDiscount(coupon) {
      if (coupon.couponType === 1) {
        return `-¥${coupon.discountAmount}`
      } else if (coupon.couponType === 2) {
        const rate = (1 - parseFloat(coupon.discountRate || 0)) * 10
        return `${rate}折`
      }
      return ''
    },
    resetPayForm() {
      this.payForm.payMethod = 3
      this.payForm.payType = 2
      this.payForm.couponId = null
      this.discountAmount = 0
      this.currentBill = {}
      this.availableCoupons = []
    },
    async confirmPay() {
      if (!this.payForm.payMethod) {
        this.$message.warning('请选择支付方式')
        return
      }
      
      if (!this.payForm.payType) {
        this.$message.warning('请选择支付类型')
        return
      }
      
      // 余额支付时检查余额
      if (this.payForm.payMethod === 3) {
        if (this.userBalance === null || this.userBalance < this.actualPayAmount) {
          this.$message.error('余额不足，请先充值')
          return
        }
      }
      
      this.payLoading = true
      try {
        const params = {
          id: this.currentBill.id,
          payMethod: this.payForm.payMethod,
          payType: this.payForm.payType
        }
        
        if (this.payForm.couponId) {
          params.couponId = this.payForm.couponId
        }
        
        const res = await this.$http.post('/bill/pay_with_method', params)
        if (res.data.code === 200) {
          this.$message.success(res.data.message || '支付成功')
          this.payDialogVisible = false
          this.loadData()
          // 如果是普通用户，刷新个人中心的余额
          if (this.userType === 1 && this.userId) {
            await this.refreshUserBalance()
          }
        } else {
          this.$message.error(res.data.message || '支付失败')
        }
      } catch (error) {
        if (error.response && error.response.data && error.response.data.message) {
          this.$message.error(error.response.data.message)
        } else {
          this.$message.error('支付失败，请稍后重试')
        }
      } finally {
        this.payLoading = false
      }
    },
    async refreshUserBalance() {
      try {
        const res = await this.$http.post('/wallet/get_balance', { userId: this.userId })
        if (res.data.code === 200) {
          // 更新localStorage中的用户余额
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
    handleDelete(row) {
      this.$confirm('确定要删除该账单吗？', '提示', {
        type: 'warning'
      }).then(async () => {
        try {
          const res = await this.$http.post('/bill/delete_by_id', { id: row.id })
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
    getUserName(userId) {
      if (!userId) return '-'
      const user = this.userMap[userId]
      if (user) {
        return user.name || user.username || `用户${userId}`
      }
      return `用户${userId}`
    },
    getRecordInfo(recordId) {
      if (!recordId) return '-'
      const record = this.recordMap[recordId]
      if (record) {
        // 获取充电桩名称
        let stationName = ''
        if (record.stationId) {
          const station = this.stationMap[record.stationId]
          if (station) {
            stationName = `${station.stationName} (${station.location || ''})`
          } else {
            stationName = `充电桩${record.stationId}`
          }
        }
        // 格式化时间
        const timeInfo = record.startTime ? this.formatDateTime(record.startTime) : ''
        if (stationName && timeInfo) {
          return `${stationName} - ${timeInfo}`
        } else if (stationName) {
          return stationName
        } else if (timeInfo) {
          return timeInfo
        }
        return `记录${recordId}`
      }
      return `记录${recordId}`
    },
    formatDateTime(dateTime) {
      if (!dateTime) return ''
      const date = new Date(dateTime)
      const year = date.getFullYear()
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      const hours = String(date.getHours()).padStart(2, '0')
      const minutes = String(date.getMinutes()).padStart(2, '0')
      return `${year}-${month}-${day} ${hours}:${minutes}`
    }
  },
  computed: {
    actualPayAmount() {
      const originalAmount = parseFloat(this.currentBill.amount || 0)
      const discount = parseFloat(this.discountAmount || 0)
      const actual = originalAmount - discount
      return actual > 0 ? actual : 0
    }
  }
}
</script>

<style scoped>
.bill-management {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.bill-management h2 {
  margin-bottom: 20px;
  color: #303133;
}
</style>

