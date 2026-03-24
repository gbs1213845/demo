<template>
  <div class="coupon-management">
    <h2>优惠券管理</h2>
    <el-row :gutter="20" class="toolbar">
      <el-col :span="6">
        <el-button type="primary" @click="handleAdd">发放优惠券</el-button>
      </el-col>
    </el-row>
    <el-table :data="tableData" border stripe style="margin-top: 20px;">
      <el-table-column prop="couponName" label="优惠券名称" align="center"></el-table-column>
      <el-table-column prop="couponType" label="类型" align="center">
        <template slot-scope="scope">
          {{ scope.row.couponType === 1 ? '满减券' : '折扣券' }}
        </template>
      </el-table-column>
      <el-table-column label="优惠内容" align="center">
        <template slot-scope="scope">
          <span v-if="scope.row.couponType === 1" style="color: #F56C6C; font-weight: bold;">
            减¥{{ parseFloat(scope.row.discountAmount || 0).toFixed(2) }}
          </span>
          <span v-else style="color: #67C23A; font-weight: bold;">
            {{ (1 - parseFloat(scope.row.discountRate || 0)) * 10 }}折
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="minAmount" label="使用门槛" align="center">
        <template slot-scope="scope">
          <span v-if="scope.row.minAmount">满¥{{ parseFloat(scope.row.minAmount).toFixed(2) }}可用</span>
          <span v-else style="color: #909399;">无门槛</span>
        </template>
      </el-table-column>
      <el-table-column label="发放数量" align="center">
        <template slot-scope="scope">
          <span v-if="scope.row.totalCount === -1">不限量</span>
          <span v-else>{{ scope.row.totalCount }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="receivedCount" label="已领取" align="center"></el-table-column>
      <el-table-column prop="status" label="状态" align="center">
        <template slot-scope="scope">
          <el-tag :type="getStatusType(scope.row.status)">
            {{ getStatusText(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="有效期" align="center" width="200">
        <template slot-scope="scope">
          <div>{{ formatDateTime(scope.row.startTime) }}</div>
          <div style="color: #909399;">至</div>
          <div>{{ formatDateTime(scope.row.endTime) }}</div>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="150">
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
        <el-form-item label="优惠券名称" required>
          <el-input v-model="form.couponName" placeholder="请输入优惠券名称"></el-input>
        </el-form-item>
        <el-form-item label="优惠券类型" required>
          <el-radio-group v-model="form.couponType" @change="handleCouponTypeChange">
            <el-radio :label="1">满减券</el-radio>
            <el-radio :label="2">折扣券</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.couponType === 1" label="优惠金额(元)" required>
          <el-input-number 
            v-model="form.discountAmount" 
            :min="0.01" 
            :precision="2" 
            :step="1"
            style="width: 100%;"
            placeholder="请输入优惠金额">
          </el-input-number>
        </el-form-item>
        <el-form-item v-if="form.couponType === 2" label="折扣比例" required>
          <el-input-number 
            v-model="form.discountRate" 
            :min="0.01" 
            :max="0.99" 
            :precision="2" 
            :step="0.1"
            style="width: 100%;"
            placeholder="如0.1表示9折">
          </el-input-number>
          <div style="color: #909399; font-size: 12px; margin-top: 5px;">
            提示：0.1表示9折，0.2表示8折
          </div>
        </el-form-item>
        <el-form-item label="使用门槛(元)">
          <el-input-number 
            v-model="form.minAmount" 
            :min="0" 
            :precision="2" 
            :step="10"
            style="width: 100%;"
            placeholder="0表示无门槛">
          </el-input-number>
        </el-form-item>
        <el-form-item label="发放数量" required>
          <el-input-number 
            v-model="form.totalCount" 
            :min="-1" 
            :step="10"
            style="width: 100%;"
            placeholder="-1表示不限量">
          </el-input-number>
          <div style="color: #909399; font-size: 12px; margin-top: 5px;">
            提示：-1表示不限量，其他数字表示发放总数
          </div>
        </el-form-item>
        <el-form-item label="状态" required>
          <el-select v-model="form.status" style="width: 100%;">
            <el-option label="发放中" :value="1"></el-option>
            <el-option label="已结束" :value="2"></el-option>
            <el-option label="已禁用" :value="3"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="有效期开始" required>
          <el-date-picker
            v-model="form.startTime"
            type="datetime"
            format="yyyy-MM-dd HH:mm:ss"
            value-format="yyyy-MM-dd HH:mm:ss"
            style="width: 100%;"
            placeholder="选择开始时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="有效期结束" required>
          <el-date-picker
            v-model="form.endTime"
            type="datetime"
            format="yyyy-MM-dd HH:mm:ss"
            value-format="yyyy-MM-dd HH:mm:ss"
            style="width: 100%;"
            placeholder="选择结束时间">
          </el-date-picker>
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
  name: 'CouponManagement',
  data() {
    return {
      tableData: [],
      currentPage: 1,
      pageSize: 10,
      total: 0,
      dialogVisible: false,
      dialogTitle: '发放优惠券',
      form: {}
    }
  },
  mounted() {
    this.loadData()
  },
  methods: {
    async loadData() {
      try {
        const res = await this.$http.post('/coupon/query_page', {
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
      this.dialogTitle = '发放优惠券'
      this.form = {
        couponType: 1,
        status: 1,
        totalCount: -1,
        receivedCount: 0,
        discountAmount: null,
        discountRate: null,
        minAmount: null
      }
      this.dialogVisible = true
    },
    handleEdit(row) {
      this.dialogTitle = '编辑优惠券'
      this.form = { ...row }
      this.dialogVisible = true
    },
    handleCouponTypeChange() {
      // 切换类型时清空另一个字段
      if (this.form.couponType === 1) {
        this.form.discountRate = null
      } else {
        this.form.discountAmount = null
      }
    },
    async handleSave() {
      if (!this.form.couponName) {
        this.$message.warning('请输入优惠券名称')
        return
      }
      if (!this.form.couponType) {
        this.$message.warning('请选择优惠券类型')
        return
      }
      if (this.form.couponType === 1 && !this.form.discountAmount) {
        this.$message.warning('请输入优惠金额')
        return
      }
      if (this.form.couponType === 2 && !this.form.discountRate) {
        this.$message.warning('请输入折扣比例')
        return
      }
      if (!this.form.startTime || !this.form.endTime) {
        this.$message.warning('请选择有效期')
        return
      }
      if (new Date(this.form.startTime) >= new Date(this.form.endTime)) {
        this.$message.warning('结束时间必须大于开始时间')
        return
      }

      try {
        const res = await this.$http.post('/coupon/save', this.form)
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
      this.$confirm('确定要删除该优惠券吗？', '提示', {
        type: 'warning'
      }).then(async () => {
        try {
          const res = await this.$http.post('/coupon/delete_by_id', { id: row.id })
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
      const map = {
        1: 'success',
        2: 'info',
        3: 'danger'
      }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = {
        1: '发放中',
        2: '已结束',
        3: '已禁用'
      }
      return map[status] || '未知'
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
.coupon-management {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
}

.coupon-management h2 {
  margin-bottom: 20px;
  color: #303133;
}

.toolbar {
  margin-bottom: 20px;
}
</style>

