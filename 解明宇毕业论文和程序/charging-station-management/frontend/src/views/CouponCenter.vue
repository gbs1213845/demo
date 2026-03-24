<template>
  <div class="coupon-center">
    <h2>优惠券中心</h2>
    
    <!-- 我的优惠券标签页 -->
    <el-tabs v-model="activeTab" @tab-click="handleTabClick">
      <el-tab-pane label="可领取" name="available">
        <el-row :gutter="20" style="margin-top: 20px;">
          <el-col :span="8" v-for="coupon in availableCoupons" :key="coupon.id" style="margin-bottom: 20px;">
            <el-card class="coupon-card" :class="{ 'received': coupon.receivedCount > 0 }">
              <div class="coupon-content">
                <div class="coupon-left">
                  <div class="coupon-type">
                    <span v-if="coupon.couponType === 1" class="discount-amount">
                      ¥{{ parseFloat(coupon.discountAmount || 0).toFixed(0) }}
                    </span>
                    <span v-else class="discount-rate">
                      {{ (1 - parseFloat(coupon.discountRate || 0)) * 10 }}折
                    </span>
                  </div>
                  <div class="coupon-name">{{ coupon.couponName }}</div>
                </div>
                <div class="coupon-right">
                  <div class="coupon-info">
                    <div v-if="coupon.minAmount" class="min-amount">
                      满¥{{ parseFloat(coupon.minAmount).toFixed(0) }}可用
                    </div>
                    <div v-else class="min-amount">无门槛</div>
                    <div class="valid-time">
                      {{ formatDate(coupon.startTime) }} 至 {{ formatDate(coupon.endTime) }}
                    </div>
                  </div>
                  <el-button 
                    v-if="coupon.receivedCount === 0" 
                    type="primary" 
                    size="small"
                    @click="handleReceive(coupon)"
                    :loading="receivingCouponId === coupon.id">
                    立即领取
                  </el-button>
                  <el-button 
                    v-else 
                    type="info" 
                    size="small" 
                    disabled>
                    已领取
                  </el-button>
                </div>
              </div>
            </el-card>
          </el-col>
        </el-row>
        <el-empty v-if="availableCoupons.length === 0" description="暂无可用优惠券"></el-empty>
      </el-tab-pane>
      
      <el-tab-pane label="我的优惠券" name="myCoupons">
        <el-tabs v-model="myCouponStatus" @tab-click="handleMyCouponTabClick" style="margin-top: 20px;">
          <el-tab-pane label="未使用" name="1"></el-tab-pane>
          <el-tab-pane label="已使用" name="2"></el-tab-pane>
          <el-tab-pane label="已过期" name="3"></el-tab-pane>
        </el-tabs>
        <el-row :gutter="20" style="margin-top: 20px;">
          <el-col :span="8" v-for="item in myCoupons" :key="item.userCoupon.id" style="margin-bottom: 20px;">
            <el-card class="coupon-card" :class="getCouponCardClass(item.userCoupon.status)">
              <div class="coupon-content">
                <div class="coupon-left">
                  <div class="coupon-type">
                    <span v-if="item.coupon.couponType === 1" class="discount-amount">
                      ¥{{ parseFloat(item.coupon.discountAmount || 0).toFixed(0) }}
                    </span>
                    <span v-else class="discount-rate">
                      {{ (1 - parseFloat(item.coupon.discountRate || 0)) * 10 }}折
                    </span>
                  </div>
                  <div class="coupon-name">{{ item.coupon.couponName }}</div>
                </div>
                <div class="coupon-right">
                  <div class="coupon-info">
                    <div v-if="item.coupon.minAmount" class="min-amount">
                      满¥{{ parseFloat(item.coupon.minAmount).toFixed(0) }}可用
                    </div>
                    <div v-else class="min-amount">无门槛</div>
                    <div class="valid-time">
                      {{ formatDate(item.coupon.startTime) }} 至 {{ formatDate(item.coupon.endTime) }}
                    </div>
                    <div v-if="item.userCoupon.status === 2" class="use-time">
                      使用时间：{{ formatDateTime(item.userCoupon.useTime) }}
                    </div>
                    <div v-else class="receive-time">
                      领取时间：{{ formatDateTime(item.userCoupon.receiveTime) }}
                    </div>
                  </div>
                  <el-tag :type="getStatusTagType(item.userCoupon.status)" size="small">
                    {{ getStatusText(item.userCoupon.status) }}
                  </el-tag>
                </div>
              </div>
            </el-card>
          </el-col>
        </el-row>
        <el-empty v-if="myCoupons.length === 0" description="暂无优惠券"></el-empty>
        <el-pagination
          v-if="myCouponTotal > 0"
          @current-change="handleMyCouponPageChange"
          :current-page="myCouponCurrentPage"
          :page-size="myCouponPageSize"
          :total="myCouponTotal"
          layout="total, prev, pager, next"
          style="margin-top: 20px; text-align: center;">
        </el-pagination>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
export default {
  name: 'CouponCenter',
  data() {
    return {
      activeTab: 'available',
      availableCoupons: [],
      myCoupons: [],
      myCouponStatus: '1',
      myCouponCurrentPage: 1,
      myCouponPageSize: 10,
      myCouponTotal: 0,
      userId: null,
      receivingCouponId: null
    }
  },
  mounted() {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    this.userId = user.id || null
    this.loadAvailableCoupons()
  },
  methods: {
    async loadAvailableCoupons() {
      try {
        const res = await this.$http.post('/coupon/query_available', {
          userId: this.userId,
          current: 1,
          size: 100
        })
        if (res.data.code === 200) {
          this.availableCoupons = res.data.data.records || []
        }
      } catch (error) {
        this.$message.error('加载优惠券失败')
      }
    },
    async loadMyCoupons() {
      try {
        const res = await this.$http.post('/coupon/query_user_coupons_detail', {
          userId: this.userId,
          status: parseInt(this.myCouponStatus),
          current: this.myCouponCurrentPage,
          size: this.myCouponPageSize
        })
        if (res.data.code === 200) {
          this.myCoupons = res.data.data.records || []
          this.myCouponTotal = res.data.data.total || 0
        }
      } catch (error) {
        this.$message.error('加载我的优惠券失败')
      }
    },
    async handleReceive(coupon) {
      this.receivingCouponId = coupon.id
      try {
        const res = await this.$http.post('/coupon/receive', {
          userId: this.userId,
          couponId: coupon.id
        })
        if (res.data.code === 200) {
          this.$message.success('领取成功')
          this.loadAvailableCoupons()
          if (this.activeTab === 'myCoupons') {
            this.loadMyCoupons()
          }
        } else {
          this.$message.error(res.data.message || '领取失败')
        }
      } catch (error) {
        if (error.response && error.response.data && error.response.data.message) {
          this.$message.error(error.response.data.message)
        } else {
          this.$message.error('领取失败')
        }
      } finally {
        this.receivingCouponId = null
      }
    },
    handleTabClick(tab) {
      if (tab.name === 'myCoupons') {
        this.loadMyCoupons()
      }
    },
    handleMyCouponTabClick(tab) {
      this.myCouponStatus = tab.name
      this.myCouponCurrentPage = 1
      this.loadMyCoupons()
    },
    handleMyCouponPageChange(page) {
      this.myCouponCurrentPage = page
      this.loadMyCoupons()
    },
    getCouponCardClass(status) {
      const map = {
        1: 'unused',
        2: 'used',
        3: 'expired'
      }
      return map[status] || ''
    },
    getStatusTagType(status) {
      const map = {
        1: 'success',
        2: 'info',
        3: 'danger'
      }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = {
        1: '未使用',
        2: '已使用',
        3: '已过期'
      }
      return map[status] || '未知'
    },
    formatDate(dateTime) {
      if (!dateTime) return ''
      const date = new Date(dateTime)
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      return `${month}-${day}`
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
  }
}
</script>

<style scoped>
.coupon-center {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.coupon-center h2 {
  margin-bottom: 20px;
  color: #303133;
}

.coupon-card {
  height: 150px;
  cursor: pointer;
  transition: all 0.3s;
}

.coupon-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.coupon-card.received {
  opacity: 0.6;
}

.coupon-content {
  display: flex;
  height: 100%;
}

.coupon-left {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  border-right: 2px dashed #e0e0e0;
  padding-right: 20px;
}

.coupon-type {
  font-size: 32px;
  font-weight: bold;
  margin-bottom: 10px;
}

.discount-amount {
  color: #F56C6C;
}

.discount-rate {
  color: #67C23A;
}

.coupon-name {
  font-size: 14px;
  color: #606266;
}

.coupon-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding-left: 20px;
}

.coupon-info {
  flex: 1;
}

.min-amount {
  font-size: 12px;
  color: #909399;
  margin-bottom: 5px;
}

.valid-time {
  font-size: 12px;
  color: #909399;
  margin-bottom: 5px;
}

.use-time,
.receive-time {
  font-size: 11px;
  color: #C0C4CC;
  margin-top: 5px;
}

.coupon-card.unused {
  border-left: 4px solid #67C23A;
}

.coupon-card.used {
  border-left: 4px solid #909399;
  opacity: 0.7;
}

.coupon-card.expired {
  border-left: 4px solid #F56C6C;
  opacity: 0.6;
}
</style>

