充电桩管理系统
==================

技术栈
--------
后端: JDK8 + Maven + MyBatisPlus + SpringBoot + MySQL
前端: Vue + ElementUI

项目结构
--------
backend/          - 后端SpringBoot项目
frontend/         - 前端Vue项目

数据库配置
--------
数据库名称: charging_station_db
用户名: root
密码: 123456
初始化SQL文件: backend/src/main/resources/sql/init.sql

默认账号
--------
管理员: admin / 123456
普通用户: user1 / 123456

启动方式
--------
1. 数据库初始化
   - 执行 backend/src/main/resources/sql/init.sql 文件

2. 启动后端
   - 进入 backend 目录
   - 执行: mvn spring-boot:run
   - 后端访问地址: http://localhost:8080

3. 启动前端
   - 进入 frontend 目录
   - 执行: npm install
   - 执行: npm run serve
   - 前端访问地址: http://localhost:8081

功能模块
--------
1. 用户注册登录
2. 充电桩管理
3. 预约管理
4. 充电记录
5. 账单管理
6. 用户管理（管理员）
7. 统计信息

接口说明
--------
所有接口采用 RESTful 风格，使用 POST 和 GET 请求
每个控制器包含以下基础方法:
- query_page: 分页查询
- delete_by_id: 根据ID删除
- save: 保存
- select_by_id: 根据ID查询

重要提示
--------
1. 登录页和注册页的背景图片需要自己替换，位置在:
   frontend/src/assets/login-bg.jpg

2. 密码采用明文存储，所有测试账号密码都是 123456

3. 删除操作采用物理删除，不会保留记录

4. 状态值使用数字: 1-启用/是, 0-禁用/否

