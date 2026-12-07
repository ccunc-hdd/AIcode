<template>
  <div class="app-container">
    <div class="page-container">
      <!-- Left Sidebar -->
      <div class="left-sidebar">
        <!-- User Info & Stats -->
        <div class="sidebar-header">
          <div class="user-info">
            <div class="user-avatar">
              <i class="fas fa-user"></i>
            </div>
            <div class="user-details">
              <div class="user-name">{{ currentUser.name }}</div>
              <div class="user-dept">{{ currentUser.dept }}</div>
            </div>
          </div>
          <div class="stats-cards">
            <div class="stat-card" :class="{ active: currentFilter === 'unread' }" @click="applyFilter('unread')">
              <div class="stat-number">{{ unreadCount }}</div>
              <div class="stat-label">未读</div>
            </div>
            <div class="stat-card" :class="{ active: currentFilter === 'starred' }" @click="applyFilter('starred')">
              <div class="stat-number">{{ starredCount }}</div>
              <div class="stat-label">星标</div>
            </div>
            <div class="stat-card" :class="{ active: currentFilter === 'today' }" @click="applyFilter('today')">
              <div class="stat-number">{{ todayCount }}</div>
              <div class="stat-label">今日</div>
            </div>
          </div>
        </div>

        <!-- Navigation Tabs -->
        <div class="nav-tabs">
          <div class="nav-tab" :class="{ active: activeTab === 'inbox' }" @click="switchTab('inbox')">
            <i class="fas fa-inbox"></i>
            <span>收件箱</span>
          </div>
          <div class="nav-tab" :class="{ active: activeTab === 'compose' }" @click="switchTab('compose')">
            <i class="fas fa-pen"></i>
            <span>发消息</span>
          </div>
          <div class="nav-tab" :class="{ active: activeTab === 'sent' }" @click="switchTab('sent')">
            <i class="fas fa-paper-plane"></i>
            <span>已发送</span>
          </div>
          <div class="nav-tab" :class="{ active: activeTab === 'drafts' }" @click="switchTab('drafts')">
            <i class="fas fa-file-alt"></i>
            <span>草稿箱</span>
          </div>
          <div class="nav-tab" :class="{ active: activeTab === 'trash' }" @click="switchTab('trash')">
            <i class="fas fa-trash"></i>
            <span>垃圾箱</span>
          </div>
        </div>

        <!-- Sidebar Footer -->
        <div class="sidebar-footer">
          <!-- Quick Filter Panel -->
          <div class="panel">
            <div class="panel-header" @click="togglePanel('filters')">
              <div class="panel-title">
                <i class="fas fa-filter"></i>
                快速筛选
              </div>
              <i class="fas fa-chevron-up panel-toggle" :class="{ collapsed: !panels.filters }"></i>
            </div>
            <div class="panel-content" :class="{ collapsed: !panels.filters }">
              <div class="filter-group">
                <div class="filter-group-title">
                  <span>状态筛选</span>
                </div>
                <div class="filter-tags">
                  <span class="filter-tag" :class="{ active: currentFilter === 'unread' }" @click="applyFilter('unread')">未读</span>
                  <span class="filter-tag" :class="{ active: currentFilter === 'read' }" @click="applyFilter('read')">已读</span>
                  <span class="filter-tag" :class="{ active: currentFilter === 'starred' }" @click="applyFilter('starred')">星标</span>
                  <span class="filter-tag" :class="{ active: currentFilter === 'today' }" @click="applyFilter('today')">今日</span>
                  <span class="filter-tag" :class="{ active: currentFilter === 'attachment' }" @click="applyFilter('attachment')">带附件</span>
                  <span class="filter-tag" :class="{ active: currentFilter === 'reply' }" @click="applyFilter('reply')">需回复</span>
                  <span class="filter-tag" :class="{ active: currentFilter === 'urgent' }" @click="applyFilter('urgent')">高优先级</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Content Area -->
      <div class="right-content scrollbar-thin">
        <div class="content-wrapper">
          <!-- Inbox View -->
          <div v-show="activeTab === 'inbox'">
            <!-- Toolbar -->
            <div class="toolbar">
              <div class="toolbar-left">
                <el-input v-model="searchKeyword" placeholder="搜索主题或内容..." prefix-icon="Search" clearable style="width: 200px;"></el-input>
                <el-select v-model="filterType" placeholder="请选择消息类型" clearable style="width: 140px;">
                  <el-option label="全部" value=""></el-option>
                  <el-option label="系统通知" value="system"></el-option>
                  <el-option label="工作消息" value="work"></el-option>
                  <el-option label="个人消息" value="personal"></el-option>
                </el-select>
                <el-select v-model="filterPriority" placeholder="请选择优先级" clearable style="width: 130px;">
                  <el-option label="全部" value=""></el-option>
                  <el-option label="普通" value="normal"></el-option>
                  <el-option label="重要" value="important"></el-option>
                  <el-option label="紧急" value="urgent"></el-option>
                </el-select>
                <el-date-picker v-model="filterDate" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 240px;"></el-date-picker>
                <el-button type="primary" icon="Search" @click="handleInboxSearch">查询</el-button>
                <el-button icon="Refresh" @click="resetInboxFilters">重置</el-button>
              </div>
              <div class="toolbar-right">
                <el-button size="small" icon="Check" @click="markAsRead">标记已读</el-button>
                <el-button size="small" icon="Star" @click="toggleStar">星标</el-button>
                <el-button size="small" icon="Delete" @click="moveToTrash">删除</el-button>
              </div>
            </div>

            <!-- Message List -->
            <div class="message-list">
              <div v-if="filteredMessages.length === 0" class="empty-state">
                <i class="fas fa-envelope-open-text"></i>
                <p>{{ filterEmptyText }}</p>
              </div>
              <div v-for="msg in filteredMessages" :key="msg.id"
                   class="message-card"
                   :class="{ active: selectedMessage && selectedMessage.id === msg.id, unread: !msg.isRead }"
                   @click="selectMessage(msg)">
                <el-checkbox v-model="msg.checked" class="message-checkbox" @click.stop></el-checkbox>
                <div class="message-avatar">
                  <i class="fas fa-user"></i>
                </div>
                <div class="message-content">
                  <div class="message-header">
                    <span class="message-sender">{{ msg.senderName }}</span>
                    <span class="message-time">{{ formatTime(msg.createTime) }}</span>
                  </div>
                  <div class="message-subject">{{ msg.subject }}</div>
                  <div class="message-summary">{{ msg.summary }}</div>
                  <div class="message-footer">
                    <div class="message-tags">
                      <span class="message-tag" :class="'tag-' + msg.priority">{{ msg.priorityText }}</span>
                      <span class="message-tag tag-attachment" v-if="msg.hasAttachment === true || msg.hasAttachment === '1'">
                        <i class="fas fa-paperclip"></i> 附件
                      </span>
                    </div>
                    <div class="message-actions">
                      <span class="action-btn" v-if="isWorkflowMessage(msg)" @click.stop="handleFlowTask(msg)">
                        <i class="fas fa-check-circle"></i> 办理
                      </span>
                      <span class="action-btn" @click.stop="replyMessage(msg)">
                        <i class="fas fa-reply"></i> 回复
                      </span>
                      <span class="action-btn" @click.stop="toggleMessageStar(msg)">
                        <i class="fas fa-star"></i> 标记
                      </span>
                      <span class="action-btn" @click.stop="deleteMessage(msg)">
                        <i class="fas fa-trash"></i> 删除
                      </span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            <div v-if="filteredMessages.length > 0" style="text-align: center; margin-top: 20px;">
              <el-pagination
                layout="prev, pager, next, jumper, ->, total"
                :current-page="pageNum"
                :page-size="pageSize"
                :total="inboxTotal"
                @current-change="handleInboxPageChange"
              ></el-pagination>
            </div>

            <!-- Detail Panel -->
            <div v-if="selectedMessage" class="detail-panel">
              <div class="detail-header">
                <span class="detail-title">{{ selectedMessage.subject }}</span>
                <el-button size="mini" @click="selectedMessage = null">
                  <i class="fas fa-times"></i>
                </el-button>
              </div>
              <el-tabs v-model="detailTab" class="detail-tabs">
                <el-tab-pane label="详情" name="detail">
                  <div class="detail-content">
                    <div class="detail-row">
                      <span class="detail-label">发件人：</span>
                      <span class="detail-value">{{ selectedMessage.senderName }} ({{ selectedMessage.senderDept }})</span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">收件人：</span>
                      <span class="detail-value">我</span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">接收时间：</span>
                      <span class="detail-value">{{ selectedMessage.createTime }}</span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">优先级：</span>
                      <span class="detail-value">
                        <span class="message-tag" :class="'tag-' + selectedMessage.priority">{{ selectedMessage.priorityText }}</span>
                      </span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">消息类型：</span>
                      <span class="detail-value">{{ selectedMessage.typeText }}</span>
                    </div>
                    <div class="detail-row" v-if="selectedMessage.hasAttachment || selectedMessage.hasAttachment === '1'">
                      <span class="detail-label">附件：</span>
                      <span class="detail-value">
                        <div class="attachment-list">
                          <div class="attachment-item" v-for="att in selectedMessage.attachments || []" :key="att.id">
                            <i class="fas fa-file-alt"></i>
                            {{ att.fileName }}
                            <i class="fas fa-download attachment-download" @click.stop="downloadMessageAttachment(att)" title="下载"></i>
                          </div>
                          <div v-if="!selectedMessage.attachments || selectedMessage.attachments.length === 0">
                            暂无附件
                          </div>
                        </div>
                      </span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">消息内容：</span>
                    </div>
                    <div style="padding: 15px; background: #f5f7fa; border-radius: 6px; margin-top: 10px;">
                      <p style="line-height: 1.8; color: #303133; white-space: pre-wrap;">{{ selectedMessage.content }}</p>
                    </div>
                  </div>
                </el-tab-pane>
                <el-tab-pane label="附件与轨迹" name="attachments">
                  <div class="detail-content">
                    <h4 style="margin-bottom: 15px; color: #303133;">附件列表</h4>
                    <div class="attachment-list" style="margin-bottom: 20px;">
                      <div class="attachment-item" v-for="att in selectedMessage.attachments || []" :key="att.id">
                        <i class="fas fa-file-alt"></i>
                        {{ att.fileName }} <span v-if="att.fileSize">({{ (att.fileSize / 1024).toFixed(1) }}KB)</span>
                        <i class="fas fa-download attachment-download" @click="downloadMessageAttachment(att)" title="下载"></i>
                      </div>
                      <div v-if="!selectedMessage.attachments || selectedMessage.attachments.length === 0">
                        暂无附件
                      </div>
                    </div>
                    <h4 style="margin-bottom: 15px; color: #303133;">消息轨迹</h4>
                    <div class="timeline">
                      <div class="timeline-item" v-for="item in selectedMessage.timelines || []" :key="item.id">
                        <div class="timeline-time">{{ item.createTime }}</div>
                        <div class="timeline-content">{{ item.operatorName }} {{ item.actionDesc }}</div>
                      </div>
                      <div v-if="!selectedMessage.timelines || selectedMessage.timelines.length === 0">
                        暂无轨迹记录
                      </div>
                    </div>
                  </div>
                </el-tab-pane>
<!--                <el-tab-pane label="处理" name="process">-->
<!--                  <div class="detail-content">-->
<!--                    <h4 style="margin-bottom: 15px; color: #303133;">处理进度</h4>-->
<!--                    <div class="progress-bar">-->
<!--                      <div class="progress-step completed">-->
<!--                        <div class="progress-line"></div>-->
<!--                        <div class="progress-dot"><i class="fas fa-check"></i></div>-->
<!--                        <div class="progress-label">接收</div>-->
<!--                      </div>-->
<!--                      <div class="progress-step active">-->
<!--                        <div class="progress-line"></div>-->
<!--                        <div class="progress-dot">2</div>-->
<!--                        <div class="progress-label">处理中</div>-->
<!--                      </div>-->
<!--                      <div class="progress-step">-->
<!--                        <div class="progress-line"></div>-->
<!--                        <div class="progress-dot">3</div>-->
<!--                        <div class="progress-label">已完成</div>-->
<!--                      </div>-->
<!--                    </div>-->
<!--                    <h4 style="margin-bottom: 15px; color: #303133;">处理操作</h4>-->
<!--                    <el-input type="textarea" :rows="4" placeholder="输入回复内容..." style="margin-bottom: 15px;" v-model="replyContent"></el-input>-->
<!--                    <div style="display: flex; gap: 10px; margin-bottom: 15px;">-->
<!--                      <el-button type="primary" size="mini" @click="sendReply">-->
<!--                        <i class="fas fa-reply"></i> 发送回复-->
<!--                      </el-button>-->


<!--                    </div>-->
<!--                  </div>-->
<!--                </el-tab-pane>-->
              </el-tabs>
            </div>
          </div>

          <!-- Compose View -->
          <div v-show="activeTab === 'compose'" class="scrollbar-thin">
            <div class="section-title" style="justify-content: space-between;">
              <div style="display: flex; align-items: center;">
                <i class="fas fa-pen"></i>
                <h3>撰写新消息</h3>
              </div>
              <div class="compose-actions">
                <el-button type="primary" size="mini" @click="handleSendMessage">
                  <i class="fas fa-paper-plane"></i> 发送
                </el-button>
                <el-button size="mini" @click="showTimingDialog">
                  <i class="fas fa-clock"></i> 定时发送
                </el-button>
                <el-button size="mini" @click="handleSaveDraft">
                  <i class="fas fa-save"></i> 保存草稿
                </el-button>
              </div>
            </div>

            <!-- Recipient Selection Modal -->
            <el-dialog title="选择收件人" v-model="recipientDialogVisible" width="700px" append-to-body>
              <el-tabs v-model="recipientTab" style="margin-bottom: 15px;">
                <el-tab-pane label="部门选择" name="dept">
                  <div style="border: 1px solid #dcdfe6; border-radius: 4px; padding: 10px; max-height: 220px; overflow-y: auto;">
                    <el-tree ref="departmentTreeRef" :data="departmentTree" :props="departmentProps" node-key="id" show-checkbox @check="handleDepartmentCheck">
                      <template #default="{ node, data }">
                        <i class="fas fa-building" style="color: #409eff; margin-right: 5px;"></i>
                        <span>{{ node.label }}</span>
                      </template>
                    </el-tree>
                  </div>
                </el-tab-pane>
                <el-tab-pane label="用户选择" name="user">
                  <div style="border: 1px solid #dcdfe6; border-radius: 4px; padding: 10px; min-height: 200px; max-height: 300px; overflow-y: auto;">
                    <div v-for="user in userList" :key="user.id" style="display: flex; align-items: center; padding: 5px 0;">
                      <el-checkbox v-model="user.selected" @change="handleUserCheck(user)" style="margin-right: 10px;"></el-checkbox>
                      <div style="width: 32px; height: 32px; border-radius: 50%; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); display: flex; align-items: center; justify-content: center; color: white; font-size: 12px; margin-right: 10px;">
                        <i class="fas fa-user"></i>
                      </div>
                      <div>
                        <div style="font-size: 13px; color: #303133;">{{ user.name }}</div>
                        <div style="font-size: 11px; color: #909399;">{{ user.department }}</div>
                      </div>
                    </div>
                  </div>
                  <div style="margin-top: 10px; text-align: center;">
                    <el-pagination
                      :current-page="userPageNum"
                      :page-size="userPageSize"
                      :total="userTotal"
                      layout="prev, pager, next"
                      small
                      @current-change="handleUserPageChange"
                    />
                  </div>
                </el-tab-pane>
                <el-tab-pane label="角色选择" name="role">
                  <div style="border: 1px solid #dcdfe6; border-radius: 4px; padding: 10px; max-height: 220px; overflow-y: auto;">
                    <div v-for="role in roleList" :key="role.id" style="display: flex; align-items: center; padding: 5px 0;">
                      <el-checkbox v-model="role.selected" @change="handleRoleCheck(role)" style="margin-right: 10px;"></el-checkbox>
                      <div style="width: 32px; height: 32px; border-radius: 50%; background: linear-gradient(135deg, #e74c3c 0%, #c0392b 100%); display: flex; align-items: center; justify-content: center; color: white; font-size: 12px; margin-right: 10px;">
                        <i class="fas fa-user-tag"></i>
                      </div>
                      <div>
                        <div style="font-size: 13px; color: #303133;">{{ role.name }}</div>
                        <div style="font-size: 11px; color: #909399;">{{ role.roleKey }}</div>
                      </div>
                    </div>
                  </div>
                </el-tab-pane>
              </el-tabs>
              <div class="recipient-selected-list">
                <h4 style="margin-bottom: 10px; color: #303133;">
                  <i class="fas fa-check-circle"></i> 已选择的收件人 ({{ recipientSelection.length }})
                </h4>
                <div style="border: 1px solid #ebeef5; border-radius: 4px; padding: 10px; max-height: 150px; overflow-y: auto; background: #f5f7fa;">
                  <div v-if="recipientSelection.length === 0" style="color: #c0c4cc; text-align: center; padding: 20px 0;">
                    尚未选择任何收件人
                  </div>
                  <div v-for="(item, index) in displayedRecipients" :key="index" style="display: flex; align-items: center; justify-content: space-between; padding: 5px 0; border-bottom: 1px solid #ebeef5;">
                    <div style="display: flex; align-items: center;">
                      <i :class="item.type === 'department' ? 'fas fa-building' : (item.type === 'role' ? 'fas fa-user-tag' : 'fas fa-user')" style="margin-right: 8px;" :style="{ color: item.type === 'department' ? '#e6a23c' : (item.type === 'role' ? '#e74c3c' : '#409eff') }"></i>
                      <span style="font-size: 13px;">{{ item.name }}</span>
                      <el-tag size="mini" style="margin-left: 8px;" :type="item.type === 'department' ? 'warning' : (item.type === 'role' ? 'danger' : 'success')">{{ item.type === 'department' ? '部门' : (item.type === 'role' ? '角色' : '个人') }}</el-tag>
                    </div>
                    <el-button type="text" size="mini" style="color: #f56c6c;" @click="removeRecipientSelection(index)">
                      <i class="fas fa-times"></i>
                    </el-button>
                  </div>
                  <div v-if="recipientSelection.length > 10" style="text-align: center; padding: 10px 0; color: #909399; font-size: 12px;">
                    还有 {{ recipientSelection.length - 10 }} 个收件人...
                  </div>
                </div>
              </div>
              <template #footer>
                <el-button @click="recipientDialogVisible = false">取消</el-button>
                <el-button type="primary" @click="confirmRecipientSelection">确认选择</el-button>
              </template>
            </el-dialog>

            <!-- Template Selection Dialog -->
            <el-dialog title="选择消息模板" v-model="templateDialogVisible" width="650px" append-to-body>
              <div v-loading="templateLoading">
                <div v-if="templateList.length === 0 && !templateLoading" style="text-align: center; padding: 40px 0; color: #909399;">
                  <i class="fas fa-file-alt" style="font-size: 48px; display: block; margin-bottom: 15px; color: #dcdfe6;"></i>
                  <p>暂无可用模板</p>
                  <p style="font-size: 12px; margin-top: 10px;">请先到模板管理页面创建自己的消息模板</p>
                </div>
                <div v-else class="template-list">
                  <div v-for="tpl in templateList" :key="tpl.id" class="template-item">
                    <div class="template-item-header">
                      <div class="template-item-name">
                        <i class="fas fa-file-alt"></i>
                        {{ tpl.configName }}
                      </div>
                      <el-tag size="mini" :type="tpl.priority === 'urgent' ? 'danger' : (tpl.priority === 'important' ? 'warning' : 'success')">
                        {{ tpl.priority === 'urgent' ? '紧急' : (tpl.priority === 'important' ? '重要' : '普通') }}
                      </el-tag>
                    </div>
                    <div class="template-item-subject" v-if="tpl.configValue">
                      <strong>主题：</strong>{{ tpl.configValue }}
                    </div>
                    <div class="template-item-content">
                      {{ tpl.templateContent || tpl.content || '无内容' }}
                    </div>
                    <div style="margin-top: 8px; padding-left: 20px; font-size: 12px; color: #c0c4cc;">
                      <span v-if="tpl.messageType">类型：{{ tpl.messageType === 'system' ? '系统通知' : (tpl.messageType === 'work' ? '工作消息' : '个人消息') }}</span>
                      <span v-if="tpl.createTime" style="margin-left: 10px;">创建时间：{{ formatTime(tpl.createTime) }}</span>
                    </div>
                    <div style="margin-top: 10px; padding-left: 20px; display: flex; gap: 10px;">
                      <el-button size="mini" type="primary" @click="applyTemplate(tpl)">
                        <i class="fas fa-check"></i> 应用此模板
                      </el-button>
                      <el-button size="mini" @click="previewTemplateDetail(tpl)">
                        <i class="fas fa-eye"></i> 查看详情
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>
              <template #footer>
                <el-button @click="templateDialogVisible = false">关闭</el-button>
              </template>
            </el-dialog>

            <!-- Template Management Dialog -->
            <el-dialog title="维护消息模板" v-model="templateManageVisible" width="750px" append-to-body>
              <div style="margin-bottom: 15px; display: flex; gap: 10px;">
                <el-button size="small" type="primary" icon="Plus" @click="handleAddTemplate">新增</el-button>
              </div>
              <el-table v-loading="templateManageLoading" :data="templateManageList" style="width: 100%" max-height="400">
                <el-table-column label="模板名称" prop="configName" min-width="120" show-overflow-tooltip />
                <el-table-column label="主题" prop="configValue" min-width="150" show-overflow-tooltip />
                <el-table-column label="优先级" prop="priority" width="80">
                  <template #default="scope">
                    <el-tag size="small" :type="scope.row.priority === 'urgent' ? 'danger' : (scope.row.priority === 'important' ? 'warning' : 'success')">
                      {{ scope.row.priority === 'urgent' ? '紧急' : (scope.row.priority === 'important' ? '重要' : '普通') }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="状态" prop="status" width="80">
                  <template #default="scope">
                    <el-switch
                      v-model="scope.row.status"
                      active-value="0"
                      inactive-value="1"
                      @change="handleTemplateStatusChange(scope.row)"
                    />
                  </template>
                </el-table-column>
                <el-table-column label="创建时间" prop="createTime" width="150">
                  <template #default="scope">{{ formatTime(scope.row.createTime) }}</template>
                </el-table-column>
                <el-table-column label="操作" width="200" fixed="right">
                  <template #default="scope">
                    <el-button link type="primary" size="small" @click="handleEditTemplate(scope.row)">编辑</el-button>
                    <el-button link type="primary" size="small" @click="handleCopyTemplate(scope.row)">复制</el-button>
                    <el-button link type="danger" size="small" @click="handleDeleteTemplate(scope.row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <div v-if="templateManageList.length === 0 && !templateManageLoading" style="text-align: center; padding: 40px 0; color: #909399;">
                <i class="fas fa-file-alt" style="font-size: 36px; display: block; margin-bottom: 10px; color: #dcdfe6;"></i>
                <p>暂无模板，请点击「新增」创建</p>
              </div>
              <template #footer>
                <el-button @click="templateManageVisible = false">关闭</el-button>
              </template>
            </el-dialog>

            <!-- Template Add/Edit Dialog -->
            <el-dialog :title="templateFormTitle" v-model="templateFormVisible" width="650px" append-to-body>
              <el-form ref="templateFormRef" :model="templateFormData" label-width="100px" :rules="templateFormRules">
                <el-row>
                  <el-col :span="12">
                    <el-form-item label="模板名称" prop="configName">
                      <el-input v-model="templateFormData.configName" placeholder="请输入模板名称" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="消息类型" prop="messageType">
                      <el-select v-model="templateFormData.messageType" placeholder="请选择" style="width: 100%;">
                        <el-option label="系统通知" value="system" />
                        <el-option label="工作消息" value="work" />
                        <el-option label="个人消息" value="personal" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                </el-row>
                <el-row>
                  <el-col :span="12">
                    <el-form-item label="优先级" prop="priority">
                      <el-select v-model="templateFormData.priority" placeholder="请选择" style="width: 100%;">
                        <el-option label="普通" value="normal" />
                        <el-option label="重要" value="important" />
                        <el-option label="紧急" value="urgent" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="状态" prop="status">
                      <el-radio-group v-model="templateFormData.status">
                        <el-radio label="0">启用</el-radio>
                        <el-radio label="1">禁用</el-radio>
                      </el-radio-group>
                    </el-form-item>
                  </el-col>
                </el-row>
                <el-form-item label="默认主题" prop="configValue">
                  <el-input v-model="templateFormData.configValue" placeholder="默认填充的主题" />
                </el-form-item>
                <el-form-item label="模板内容" prop="templateContent">
                  <el-input v-model="templateFormData.templateContent" type="textarea" :rows="8" placeholder="请输入模板内容" />
                </el-form-item>
                <el-form-item label="备注" prop="remark">
                  <el-input v-model="templateFormData.remark" type="textarea" placeholder="备注信息" />
                </el-form-item>
              </el-form>
              <template #footer>
                <el-button @click="templateFormVisible = false">取消</el-button>
                <el-button type="primary" @click="submitTemplateForm">确定</el-button>
              </template>
            </el-dialog>

            <!-- Timing Send Dialog -->
            <el-dialog title="定时发送" v-model="timingDialogVisible" width="450px" append-to-body>
              <el-form label-width="100px">
                <el-form-item label="选择时间">
                  <el-date-picker
                    v-model="scheduledSendTime"
                    type="datetime"
                    placeholder="选择发送时间"
                    style="width: 100%;"
                    :disabled-date="disabledDate"
                    :default-time="defaultTime"
                  />
                </el-form-item>
                <el-form-item label="快捷选项">
                  <div style="display: flex; gap: 8px; flex-wrap: wrap;">
                    <el-button size="small" @click="setQuickTime(30)">30分钟后</el-button>
                    <el-button size="small" @click="setQuickTime(60)">1小时后</el-button>
                    <el-button size="small" @click="setQuickTime(120)">2小时后</el-button>
                    <el-button size="small" @click="setQuickTime(1440)">明天此时</el-button>
                  </div>
                </el-form-item>
                <el-alert
                  title="消息将在指定时间自动发送，在此之前可以取消或修改。"
                  type="info"
                  :closable="false"
                  style="margin-top: 10px;"
                />
              </el-form>
              <template #footer>
                <el-button @click="timingDialogVisible = false">取消</el-button>
                <el-button type="primary" @click="confirmScheduledSend">确定</el-button>
              </template>
            </el-dialog>

            <div class="compose-form">
              <div class="form-row">
                <div class="form-label">
                  <span style="color: red;">*</span> 收件人：
                </div>
                <div class="form-value">
                  <div style="display: flex; align-items: center; gap: 10px;">
                    <el-button size="mini" type="primary" @click="showRecipientDialog">
                      <i class="fas fa-users"></i> 选择收件人
                    </el-button>
                    <span style="font-size: 12px; color: #909399;">已选择 {{ composeForm.recipients.length }} 个收件人</span>
                  </div>
                  <div v-if="composeForm.recipients.length > 0" style="margin-top: 10px;">
                    <el-tag v-for="(recipient, index) in composeForm.recipients" :key="index" size="mini" style="margin-right: 5px; margin-bottom: 5px;" closable @close="removeRecipient(index)">
                      {{ recipient.name }}
                    </el-tag>
                  </div>
                  <div v-else style="margin-top: 10px; color: #c0c4cc; font-size: 13px;">
                    请点击上方按钮选择部门、用户或角色
                  </div>
                </div>
              </div>
              <div class="form-row">
                <div class="form-label">
                  <span style="color: red;">*</span> 消息主题：
                </div>
                <div class="form-value">
                  <el-input v-model="composeForm.subject" placeholder="请输入消息主题"></el-input>
                </div>
              </div>
              <div class="form-row">
                <div class="form-label">优先级：</div>
                <div class="form-value">
                  <el-radio-group v-model="composeForm.priority">
                    <el-radio label="normal">普通</el-radio>
                    <el-radio label="important">重要</el-radio>
                    <el-radio label="urgent">紧急</el-radio>
                  </el-radio-group>
                </div>
              </div>
              <div class="form-row">
                <div class="form-label">发送渠道：</div>
                <div class="form-value">
                  <el-checkbox-group v-model="composeForm.channels">
                    <el-checkbox label="site">站内信</el-checkbox>
                    <el-checkbox label="email">邮件</el-checkbox>
                    <el-checkbox label="sms">短信</el-checkbox>
                  </el-checkbox-group>
                </div>
              </div>
              <div class="form-row">
                <div class="form-label">使用模板：</div>
                <div class="form-value">
                  <el-button size="mini" @click="showTemplateDialog">
                    <i class="fas fa-file-alt"></i> 选择模板
                  </el-button>
                  <el-button size="mini" type="primary" @click="showTemplateManageDialog">
                    <i class="fas fa-cog"></i> 维护模板
                  </el-button>
                </div>
              </div>
              <div class="form-row">
                <div class="form-label">消息内容：</div>
                <div class="form-value">
                  <el-input type="textarea" :rows="8" v-model="composeForm.content" placeholder="请输入消息内容..."></el-input>
                </div>
              </div>
              <div class="form-row">
                <div class="form-label">附件上传：</div>
                <div class="form-value">
                  <el-upload
                    action="#"
                    :auto-upload="false"
                    multiple
                    :on-change="handleFileChange"
                    :file-list="uploadFileList"
                    :on-remove="handleFileRemove">
                    <el-button size="mini">
                      <i class="fas fa-upload"></i> 选择文件
                    </el-button>
                    <template #tip>
                      <div style="margin-top: 8px; font-size: 12px; color: #909399;">
                        支持上传文档、图片等文件，单个文件不超过20MB
                      </div>
                    </template>
                  </el-upload>
                  <!-- 显示已有附件 -->
                  <div v-if="composeForm.attachments && composeForm.attachments.length > 0" style="margin-top: 15px;">
                    <div style="font-size: 13px; color: #606266; margin-bottom: 8px;">已添加的附件：</div>
                    <div v-for="(att, index) in composeForm.attachments" :key="index" style="display: flex; align-items: center; padding: 8px; background: #f5f7fa; border-radius: 4px; margin-bottom: 5px;">
                      <i class="fas fa-file-alt" style="color: #409eff; margin-right: 8px;"></i>
                      <span style="flex: 1; font-size: 13px;">{{ att.name }}</span>
                      <span v-if="att.size" style="font-size: 12px; color: #909399; margin-right: 10px;">{{ (att.size / 1024).toFixed(1) }}KB</span>
                      <el-button type="text" size="mini" style="color: #f56c6c;" @click="removeAttachment(index)">
                        <i class="fas fa-times"></i> 删除
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- Sent View -->
          <div v-show="activeTab === 'sent'" class="scrollbar-thin">
            <div class="section-title">
              <i class="fas fa-paper-plane"></i>
              <h3>已发送消息</h3>
              <span class="more-link">
                <i class="fas fa-download"></i> 导出
              </span>
            </div>
            <div class="toolbar" style="border-radius: 6px;">
              <div class="toolbar-left">
                <el-input v-model="sentSearchKeyword" placeholder="搜索已发送消息..." prefix-icon="el-icon-search" style="width: 200px;" @keyup.enter="handleSentSearch"></el-input>
                <el-select v-model="sentFilterStatus" placeholder="请选择发送状态" clearable style="width: 140px;">
                  <el-option label="全部" value=""></el-option>
                  <el-option label="已发送" value="sent"></el-option>
                  <el-option label="已送达" value="delivered"></el-option>
                  <el-option label="已阅读" value="read"></el-option>
                  <el-option label="发送失败" value="failed"></el-option>
                </el-select>
                <el-select v-model="sentFilterType" placeholder="请选择消息类型" clearable style="width: 140px;">
                  <el-option label="全部" value=""></el-option>
                  <el-option label="系统通知" value="system"></el-option>
                  <el-option label="工作消息" value="work"></el-option>
                  <el-option label="个人消息" value="personal"></el-option>
                </el-select>
                <el-select v-model="sentFilterPriority" placeholder="请选择优先级" clearable style="width: 130px;">
                  <el-option label="全部" value=""></el-option>
                  <el-option label="普通" value="normal"></el-option>
                  <el-option label="重要" value="important"></el-option>
                  <el-option label="紧急" value="urgent"></el-option>
                </el-select>
                <el-date-picker v-model="sentFilterDate" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 240px;"></el-date-picker>
                <el-button size="small" @click="handleSentSearch">
                  <i class="fas fa-search"></i> 查询
                </el-button>
                <el-button size="small" @click="resetSentFilters">
                  <i class="fas fa-undo"></i> 重置
                </el-button>
              </div>
            </div>
            <div class="sent-table">
              <el-table :data="sentMessages" style="width: 100%">
                <el-table-column type="index" label="序号" width="70" align="center" />
                <el-table-column prop="subject" label="主题" min-width="200">
                  <template #default="scope">
                    <span style="cursor: pointer; color: #409eff;" @click="viewSentDetail(scope.row)">{{ scope.row.subject }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="recipients" label="接收人" min-width="150">
                  <template #default="scope">
                    <!-- 调试：显示原始数据 -->
                    <span v-if="false">DEBUG: {{ JSON.stringify(scope.row.recipients) }}</span>
                    {{ formatRecipients(scope.row) }}
                  </template>
                </el-table-column>
                <el-table-column prop="createTime" label="发送时间" min-width="150">
                  <template #default="scope">
                    {{ formatTime(scope.row.createTime) }}
                  </template>
                </el-table-column>
                <el-table-column prop="status" label="状态" min-width="100">
                  <template #default="scope">
                    <span class="status-badge" :class="'status-' + scope.row.status">{{ scope.row.statusText || scope.row.status }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="操作" min-width="150">
                  <template #default="scope">
                    <el-button size="mini" type="text" @click="viewSentDetail(scope.row)">查看</el-button>
                    <el-button size="mini" type="text" @click="copyToDraft(scope.row)">复制为草稿</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div style="text-align: center; margin-top: 20px;">
              <el-pagination
                layout="prev, pager, next, jumper, ->, total"
                :current-page="sentPageNum"
                :page-size="sentPageSize"
                :total="sentTotal"
                @current-change="handleSentPageChange"
              ></el-pagination>
            </div>

            <!-- Sent Message Detail Panel -->
            <div v-if="selectedSentMessage" class="detail-panel">
              <div class="detail-header">
                <span class="detail-title">{{ selectedSentMessage.subject }}</span>
                <el-button size="mini" @click="selectedSentMessage = null">
                  <i class="fas fa-times"></i>
                </el-button>
              </div>
              <el-tabs v-model="sentDetailTab" class="detail-tabs">
                <el-tab-pane label="详情" name="detail">
                  <div class="detail-content">
                    <div class="detail-row">
                      <span class="detail-label">发件人：</span>
                      <span class="detail-value">{{ currentUser.name }} ({{ currentUser.dept }})</span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">收件人：</span>
                      <span class="detail-value">{{ formatRecipients(selectedSentMessage) }}</span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">发送时间：</span>
                      <span class="detail-value">{{ selectedSentMessage.createTime }}</span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">优先级：</span>
                      <span class="detail-value">
                        <span class="message-tag" :class="'tag-' + selectedSentMessage.priority">{{ selectedSentMessage.priorityText || selectedSentMessage.priority }}</span>
                      </span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">消息类型：</span>
                      <span class="detail-value">{{ selectedSentMessage.typeText || selectedSentMessage.type }}</span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">发送状态：</span>
                      <span class="detail-value">
                        <span class="status-badge" :class="'status-' + selectedSentMessage.status">{{ selectedSentMessage.statusText || selectedSentMessage.status }}</span>
                      </span>
                    </div>
                    <div class="detail-row" v-if="selectedSentMessage.hasAttachment || selectedSentMessage.hasAttachment === '1'">
                      <span class="detail-label">附件：</span>
                      <span class="detail-value">
                        <div class="attachment-list">
                          <div class="attachment-item" v-for="att in selectedSentMessage.attachments || []" :key="att.id">
                            <i class="fas fa-file-alt"></i>
                            {{ att.fileName }}
                            <i class="fas fa-download attachment-download" @click="downloadAttachmentFile(att)" title="下载"></i>
                          </div>
                          <div v-if="!selectedSentMessage.attachments || selectedSentMessage.attachments.length === 0">
                            暂无附件
                          </div>
                        </div>
                      </span>
                    </div>
                    <div class="detail-row">
                      <span class="detail-label">消息内容：</span>
                    </div>
                    <div style="padding: 15px; background: #f5f7fa; border-radius: 6px; margin-top: 10px;">
                      <p style="line-height: 1.8; color: #303133; white-space: pre-wrap;">{{ selectedSentMessage.content }}</p>
                    </div>
                  </div>
                </el-tab-pane>
                <el-tab-pane label="附件与轨迹" name="attachments">
                  <div class="detail-content">
                    <h4 style="margin-bottom: 15px; color: #303133;">附件列表</h4>
                    <div class="attachment-list" style="margin-bottom: 20px;">
                      <div class="attachment-item" v-for="att in selectedSentMessage.attachments || []" :key="att.id">
                        <i class="fas fa-file-alt"></i>
                        {{ att.fileName }} <span v-if="att.fileSize">({{ (att.fileSize / 1024).toFixed(1) }}KB)</span>
                        <i class="fas fa-download attachment-download" @click="downloadAttachmentFile(att)" title="下载"></i>
                      </div>
                      <div v-if="!selectedSentMessage.attachments || selectedSentMessage.attachments.length === 0">
                        暂无附件
                      </div>
                    </div>
                    <h4 style="margin-bottom: 15px; color: #303133;">发送轨迹</h4>
                    <div class="timeline">
                      <div class="timeline-item" v-for="item in selectedSentMessage.timelines || []" :key="item.id">
                        <div class="timeline-time">{{ item.createTime }}</div>
                        <div class="timeline-content">{{ item.operatorName }} {{ item.actionDesc }}</div>
                      </div>
                      <div v-if="!selectedSentMessage.timelines || selectedSentMessage.timelines.length === 0">
                        暂无轨迹记录
                      </div>
                    </div>
                  </div>
                </el-tab-pane>
              </el-tabs>
            </div>
          </div>

          <!-- Drafts View -->
          <div v-show="activeTab === 'drafts'" class="scrollbar-thin">
            <div class="section-title">
              <i class="fas fa-file-alt"></i>
              <h3>草稿箱</h3>
              <span class="more-link" style="cursor:pointer;" @click="handleDeleteAllDrafts">
                <i class="fas fa-trash"></i> 清空草稿
              </span>
            </div>
            <div class="toolbar" style="border-radius: 6px;">
              <div class="toolbar-left">
                <el-input v-model="draftSearchKeyword" placeholder="搜索草稿..." prefix-icon="el-icon-search" style="width: 200px;" @keyup.enter="handleDraftSearch"></el-input>
                <el-button size="small" @click="handleDraftSearch">
                  <i class="fas fa-search"></i> 查询
                </el-button>
              </div>
            </div>
            <div class="draft-table">
              <el-table :data="draftList" style="width: 100%">
                <el-table-column type="index" label="序号" width="70" align="center" />
                <el-table-column prop="subject" label="主题" min-width="200">
                  <template #default="scope">
                    <span style="cursor: pointer; color: #409eff;" @click="editDraft(scope.row)">{{ scope.row.subject || '无主题' }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="messageType" label="消息类型" min-width="100">
                  <template #default="scope">
                    {{ scope.row.typeText || scope.row.messageType || '-' }}
                  </template>
                </el-table-column>
                <el-table-column label="定时发送时间" min-width="150">
                  <template #default="scope">
                    <span v-if="scope.row.scheduledSendTime" style="color: #e6a23c;">
                      <i class="fas fa-clock"></i> {{ formatDateTime(scope.row.scheduledSendTime) }}
                    </span>
                    <span v-else>-</span>
                  </template>
                </el-table-column>
                <el-table-column label="最后保存" min-width="150">
                  <template #default="scope">
                    {{ formatTime(scope.row.updateTime || scope.row.createTime) }}
                  </template>
                </el-table-column>
                <el-table-column label="操作" min-width="180">
                  <template #default="scope">
                    <el-button size="mini" type="text" @click="editDraft(scope.row)">编辑</el-button>
                    <el-button v-if="scope.row.scheduledSendTime" size="mini" type="text" @click="sendNow(scope.row)">立即发送</el-button>
                    <el-button size="mini" type="text" style="color: #f56c6c;" @click="handleDeleteDraft(scope.row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <div v-if="draftList.length === 0" class="empty-tip" style="padding: 30px 0;">暂无草稿</div>
            </div>
            <div style="text-align: center; margin-top: 20px;">
              <el-pagination
                layout="prev, pager, next, jumper, ->, total"
                :current-page="draftPageNum"
                :page-size="draftPageSize"
                :total="draftTotal"
                @current-change="handleDraftPageChange"
              ></el-pagination>
            </div>
          </div>

          <!-- Trash View -->
          <div v-show="activeTab === 'trash'" class="scrollbar-thin">
            <div class="section-title">
              <i class="fas fa-trash"></i>
              <h3>垃圾箱</h3>
            </div>
            <div class="toolbar" style="border-radius: 6px;">
              <div class="toolbar-left">
                <el-input v-model="trashSearchKeyword" placeholder="搜索垃圾箱消息..." prefix-icon="el-icon-search" style="width: 200px;" @keyup.enter="handleTrashSearch"></el-input>
                <el-button size="small" @click="handleTrashSearch">
                  <i class="fas fa-search"></i> 查询
                </el-button>
                <el-button size="small" type="danger" @click="emptyTrash">
                  <i class="fas fa-trash-alt"></i> 清空垃圾箱
                </el-button>
                <el-button size="small" @click="restoreAll">
                  <i class="fas fa-undo"></i> 恢复全部
                </el-button>
              </div>
            </div>
            <div class="trash-table">
              <el-table :data="trashMessages" style="width: 100%">
                <el-table-column type="index" label="序号" width="70" align="center" />
                <el-table-column prop="subject" label="原消息主题" min-width="200"></el-table-column>
                <el-table-column prop="senderName" label="发件人" min-width="120"></el-table-column>
                <el-table-column prop="createTime" label="原发送时间" min-width="150">
                  <template #default="scope">
                    {{ formatTime(scope.row.createTime) }}
                  </template>
                </el-table-column>
                <el-table-column prop="deleteTime" label="删除时间" min-width="150">
                  <template #default="scope">
                    {{ formatTime(scope.row.deleteTime) }}
                  </template>
                </el-table-column>
                <el-table-column prop="deleterName" label="删除人" min-width="100"></el-table-column>
                <el-table-column prop="expireDate" label="到期日期" min-width="120">
                  <template #default="scope">
                    {{ scope.row.expireDate || '-' }}
                  </template>
                </el-table-column>
                <el-table-column label="操作" min-width="120">
                  <template #default="scope">
                    <el-button size="mini" type="text" @click="restoreMessage(scope.row)">恢复</el-button>
                    <el-button size="mini" type="text" @click="permanentDelete(scope.row)">永久删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div style="text-align: center; margin-top: 20px;">
              <el-pagination
                layout="prev, pager, next, jumper, ->, total"
                :current-page="trashPageNum"
                :page-size="trashPageSize"
                :total="trashTotal"
                @current-change="handleTrashPageChange"
              ></el-pagination>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>

  <!-- 工作流办理审批组件 -->
  <component :is="flowApproveComponent" v-model="flowBusinessId" :type="'0'" :taskId="flowTaskId"
    :showAnyNode="flowShowAnyNode" :formId="flowFormPath" @refresh="loadInboxMessages"></component>
</template>

<script setup name="NoticeList">
import { ref, reactive, computed, onMounted, nextTick, shallowRef, defineAsyncComponent } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUserProfile } from '@/api/system/user'
import {
  listInbox,
  getMessage,
  sendMessage as apiSendMessage,
  replyMessage as apiReplyMessage,
  forwardMessage as apiForwardMessage,
  markAsRead as apiMarkAsRead,
  starMessage as apiStarMessage,
  deleteMessage as apiDeleteMessage,
  listSent,
  listDrafts,
  listTrash,
  saveDraft as apiSaveDraft,
  deleteDraft as apiDeleteDraft,

  getStats,
  listDepartments,
  listUsers,
  listRoles,
  restoreMessage as apiRestoreMessage,
  deleteForever as apiDeleteForever,
  emptyTrash as apiEmptyTrash,
  downloadAttachment as apiDownloadAttachment,
  uploadFile,
  listTemplates,
  listMessageTemplates,
  getMessageTemplate,
  addMessageTemplate,
  updateMessageTemplate,
  deleteMessageTemplate,
  copyMessageTemplate,
  toggleMessageTemplateStatus
} from '@/api/system/message'
import { batchTaskStatus } from '@/api/lowCode/flow'

const router = useRouter()

// 工作流办理相关
const flowApproveComponent = shallowRef(null)
const flowTaskId = ref('')
const flowBusinessId = ref('')
const flowShowAnyNode = ref(false)
const flowFormPath = ref('')
// 任务ID → 是否待办映射，用于动态判断"办理"按钮显示
const taskPendingMap = ref({})

// 动态加载审批组件的模块匹配（排除 _local：本地开发挂载源码，不进入 build:prod 产物）
const modules = import.meta.glob(['../../../**/*.vue', '!../../../**/dynamic/_local/**/*.vue'])

// 当前登录用户信息
const currentUser = ref({
  name: '加载中...',
  dept: ''
})

const activeTab = ref('inbox')
const currentFilter = ref('')
const searchKeyword = ref('')
const filterType = ref('')
const filterPriority = ref('')
const filterDate = ref('')
const detailTab = ref('detail')
const selectedMessage = ref(null)
const recipientDialogVisible = ref(false)
const recipientTab = ref('dept')
const recipientSelection = ref([])
const replyContent = ref('')
const loading = ref(false)
const pageNum = ref(1)
const pageSize = ref(5)
const inboxTotal = ref(0)

// 用户列表分页状态
const userPageNum = ref(1)
const userPageSize = ref(10)
const userTotal = ref(0)
const departmentTreeRef = ref(null)

// 已发送列表分页状态
const sentPageNum = ref(1)
const sentPageSize = ref(5)
const sentTotal = ref(0)

// 草稿箱分页状态
const draftPageNum = ref(1)
const draftPageSize = ref(20)
const draftTotal = ref(0)

// 草稿箱搜索关键词
const draftSearchKeyword = ref('')

// 正在编辑的草稿ID（用于更新草稿）
const editingDraftId = ref(null)

// 垃圾箱分页状态
const trashPageNum = ref(1)
const trashPageSize = ref(20)
const trashTotal = ref(0)

// 垃圾箱搜索关键词
const trashSearchKeyword = ref('')

// 模板选择对话框
const templateDialogVisible = ref(false)
const templateList = ref([])
const templateLoading = ref(false)

// 模板维护对话框
const templateManageVisible = ref(false)
const templateManageList = ref([])
const templateManageLoading = ref(false)
const templateFormVisible = ref(false)
const templateFormTitle = ref('')
const templateFormData = ref({
  id: undefined,
  configName: undefined,
  configValue: undefined,
  templateContent: undefined,
  messageType: 'work',
  priority: 'normal',
  status: '0',
  remark: undefined
})
const templateFormRules = {
  configName: [{ required: true, message: '模板名称不能为空', trigger: 'blur' }],
  messageType: [{ required: true, message: '消息类型不能为空', trigger: 'change' }],
  priority: [{ required: true, message: '优先级不能为空', trigger: 'change' }],
  templateContent: [{ required: true, message: '模板内容不能为空', trigger: 'blur' }]
}
const templateFormRef = ref(null)

// 定时发送对话框
const timingDialogVisible = ref(false)
const scheduledSendTime = ref(null)

// 已发送列表筛选条件
const sentSearchKeyword = ref('')
const sentFilterType = ref('')
const sentFilterPriority = ref('')
const sentFilterDate = ref('')
const sentFilterStatus = ref('')

// 已发送消息详情
const selectedSentMessage = ref(null)
const sentDetailTab = ref('detail')

const panels = reactive({
  filters: true
})

const departmentTree = ref([])

const departmentProps = {
  children: 'children',
  label: 'label'
}

const userList = ref([])
const roleList = ref([])

const composeForm = reactive({
  recipients: [],
  subject: '',
  priority: 'normal',
  channels: ['site'],
  content: '',
  type: 'work',
  attachments: []
})

// 上传文件列表（用于 el-upload 组件显示）
const uploadFileList = ref([])

const messages = ref([])

const sentMessages = ref([])
const draftList = ref([])
const trashMessages = ref([])

// 格式化时间显示
function formatTime(dateTime) {
  if (!dateTime) return ''
  const date = new Date(dateTime)
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const targetDate = new Date(date.getFullYear(), date.getMonth(), date.getDate())

  if (targetDate.getTime() === today.getTime()) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
  const yesterday = new Date(today)
  yesterday.setDate(yesterday.getDate() - 1)
  if (targetDate.getTime() === yesterday.getTime()) {
    return '昨天'
  }
  if (date.getFullYear() === now.getFullYear()) {
    return (date.getMonth() + 1) + '-' + date.getDate()
  }
  return date.getFullYear() + '-' + (date.getMonth() + 1) + '-' + date.getDate()
}

// 格式化完整年月日时分
function formatDateTime(dateTime) {
  if (!dateTime) return ''
  const date = new Date(dateTime)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}

// 格式化收件人显示
function formatRecipients(row) {
  if (!row) return '-'

  // 调试日志
  console.log('[formatRecipients] Processing row:', {
    subject: row.subject,
    hasRecipients: !!row.recipients,
    recipientsLength: row.recipients?.length,
    firstRecipient: row.recipients?.[0]
  })

  // 优先使用已格式化的收件人名称
  if (row.recipientNames) {
    console.log('[formatRecipients] Using recipientNames:', row.recipientNames)
    return row.recipientNames
  }

  // 处理toUsers数组（常见于发送消息的响应）
  if (row.toUsers && Array.isArray(row.toUsers)) {
    const result = row.toUsers.map(u => u.userName || u.nickName || u.name || u.userId || u.id).filter(Boolean).join(', ')
    console.log('[formatRecipients] Using toUsers:', result)
    return result
  }

  // 处理toDepts数组（部门收件人）
  if (row.toDepts && Array.isArray(row.toDepts)) {
    const result = row.toDepts.map(d => d.deptName || d.name || d.deptId || d.id).filter(Boolean).join(', ')
    console.log('[formatRecipients] Using toDepts:', result)
    return result
  }

  // 处理toRoles数组（角色收件人）
  if (row.toRoles && Array.isArray(row.toRoles)) {
    const result = row.toRoles.map(r => r.roleName || r.name || r.roleId || r.id).filter(Boolean).join(', ')
    console.log('[formatRecipients] Using toRoles:', result)
    return result
  }

  // 处理收件人数组
  if (row.recipients && Array.isArray(row.recipients)) {
    const result = row.recipients.map(r => {
      const name = r.recipientName || r.name || r.recipientId || r.id || r.userName || r.nickName
      console.log('[formatRecipients] Recipient item:', { recipientName: r.recipientName, extractedName: name })
      return name
    }).filter(Boolean).join(', ')
    console.log('[formatRecipients] Using recipients array:', result)
    return result
  }

  // 处理to数组（另一种常见格式）
  if (row.to && Array.isArray(row.to)) {
    const result = row.to.map(r => r.name || r.recipientName || r.userName || r.id).filter(Boolean).join(', ')
    console.log('[formatRecipients] Using to array:', result)
    return result
  }

  // 处理单个收件人对象
  if (row.recipient) {
    const result = row.recipient.recipientName || row.recipient.name || row.recipient.userName || row.recipient
    console.log('[formatRecipients] Using single recipient:', result)
    return result
  }

  // 处理单个收件人字段
  if (row.recipientName) {
    console.log('[formatRecipients] Using recipientName field:', row.recipientName)
    return row.recipientName
  }

  // 处理接收人名字段
  if (row.receiveName) {
    console.log('[formatRecipients] Using receiveName:', row.receiveName)
    return row.receiveName
  }

  // 处理接收方用户名字段
  if (row.receiverName) {
    console.log('[formatRecipients] Using receiverName:', row.receiverName)
    return row.receiverName
  }

  // 处理toName字段
  if (row.toName) {
    console.log('[formatRecipients] Using toName:', row.toName)
    return row.toName
  }

  // 处理收件人ID
  if (row.recipientId) {
    console.log('[formatRecipients] Using recipientId:', row.recipientId)
    return row.recipientId
  }

  // 处理to字段（字符串形式）
  if (typeof row.to === 'string' && row.to) {
    console.log('[formatRecipients] Using to string:', row.to)
    return row.to
  }

  console.log('[formatRecipients] No recipient data found, returning "-"')
  return '-'
}

const filteredMessages = computed(() => {
  // 确保 messages.value 是数组
  if (!Array.isArray(messages.value)) {
    return []
  }
  let result = [...messages.value]
  // 为每个消息添加 checked 属性（如果不存在），但不创建新对象
  result.forEach(m => {
    if (m.checked === undefined) {
      m.checked = false
    }
  })
  if (currentFilter.value) {
    switch (currentFilter.value) {
      case 'unread':
        result = result.filter(m => !m.isRead)
        break
      case 'read':
        result = result.filter(m => m.isRead)
        break
      case 'starred':
        result = result.filter(m => m.isStarred)
        break
      case 'attachment':
        result = result.filter(m => m.hasAttachment === true || m.hasAttachment === '1')
        break
      case 'urgent':
        result = result.filter(m => m.priority === 'urgent' || m.priority === 'important')
        break
    }
  }
  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    result = result.filter(m =>
      (m.subject && m.subject.toLowerCase().includes(keyword)) ||
      (m.summary && m.summary.toLowerCase().includes(keyword)) ||
      (m.senderName && m.senderName.toLowerCase().includes(keyword))
    )
  }
  return result
})

const filterEmptyText = computed(() => {
  if (searchKeyword.value) {
    return '未找到匹配的消息'
  }
  switch (currentFilter.value) {
    case 'unread': return '暂无未读消息'
    case 'read': return '暂无已读消息'
    case 'starred': return '暂无星标消息'
    case 'attachment': return '暂无含附件消息'
    case 'urgent': return '暂无紧急消息'
    default: return '暂无消息'
  }
})

function togglePanel(panel) {
  panels[panel] = !panels[panel]
}

function applyFilter(filter) {
  currentFilter.value = filter
  switchTab('inbox')
}

function selectMessage(msg) {
  msg.checked = !msg.checked
  selectedMessage.value = msg

  // 调用详情 API 获取完整信息（附件、轨迹等）
  getMessage(msg.id).then(response => {
    const detail = response.data || response
    if (detail) {
      // 合并附件信息到当前消息对象
      if (detail.attachments) {
        msg.attachments = detail.attachments
      } else if (detail.params && detail.params.attachments) {
        msg.attachments = detail.params.attachments
      }
      // 合并轨迹信息
      if (detail.params && detail.params.timelines) {
        msg.timelines = detail.params.timelines
      }
      // 合并收件人信息
      if (detail.recipients) {
        msg.recipients = detail.recipients
      }
    }
  }).catch(() => {
    // 获取详情失败不影响已读标记
  })

  // 如果消息未读，调用后端 API 标记为已读
  if (!msg.isRead) {
    apiMarkAsRead(String(msg.id)).then(response => {
      if (response.code === 200 || !response.code) {
        // API 成功后再更新前端状态
        msg.isRead = true
        // 重新加载统计信息
        loadStats()
      }
    }).catch(() => {
      ElMessage.error('标记已读失败')
    })
  }
}

// 下载附件
function downloadMessageAttachment(att) {
  if (!att.id) {
    ElMessage.warning('附件信息不完整')
    return
  }
  apiDownloadAttachment(att.id).then(response => {
    const blob = new Blob([response])
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = att.fileName || 'attachment'
    link.click()
    URL.revokeObjectURL(link.href)
  }).catch(() => {
    ElMessage.error('下载失败')
  })
}

// 已发送列表下载附件
function downloadAttachmentFile(att) {
  downloadMessageAttachment(att)
}

function showRecipientDialog() {
  // 恢复已选择的收件人
  recipientSelection.value = composeForm.recipients.map(r => ({ ...r }))

  // 恢复用户的选中状态
  const selectedUserIds = new Set(recipientSelection.value.filter(r => r.type === 'user').map(r => r.id))
  userList.value.forEach(u => {
    u.selected = selectedUserIds.has(u.id)
  })

  // 恢复角色的选中状态
  const selectedRoleIds = new Set(recipientSelection.value.filter(r => r.type === 'role').map(r => r.id))
  roleList.value.forEach(r => {
    r.selected = selectedRoleIds.has(r.id)
  })

  // 恢复部门树的勾选状态
  const selectedDeptIds = recipientSelection.value.filter(r => r.type === 'department').map(r => r.id)
  if (selectedDeptIds.length > 0 && departmentTreeRef.value) {
    nextTick(() => {
      departmentTreeRef.value.setCheckedKeys(selectedDeptIds)
    })
  }

  // 重新加载当前页用户
  userPageNum.value = 1
  loadUsers()

  recipientDialogVisible.value = true
}

function removeRecipient(index) {
  composeForm.recipients.splice(index, 1)
}

function removeAttachment(index) {
  composeForm.attachments.splice(index, 1)
  // 同步删除 uploadFileList 中的对应项
  if (uploadFileList.value[index]) {
    uploadFileList.value.splice(index, 1)
  }
}

// 处理文件选择
function handleFileChange(file, fileList) {
  // 将新选择的文件添加到 composeForm.attachments
  const newAttachment = {
    name: file.name,
    path: '', // 临时路径，发送前会上传到服务器
    size: file.size,
    type: file.raw?.type || '',
    raw: file.raw // 保存原始文件对象，发送时上传用
  }

  // 检查是否已存在同名文件
  const exists = composeForm.attachments.some(att => att.name === file.name)
  if (!exists) {
    composeForm.attachments.push(newAttachment)
  } else {
    ElMessage.warning(`文件 "${file.name}" 已存在`)
  }

  // 更新 uploadFileList
  uploadFileList.value = fileList
}

// 处理文件移除
function handleFileRemove(file, fileList) {
  // 从 composeForm.attachments 中移除
  const index = composeForm.attachments.findIndex(att => att.name === file.name)
  if (index > -1) {
    composeForm.attachments.splice(index, 1)
  }

  // 更新 uploadFileList
  uploadFileList.value = fileList
}

function handleDepartmentCheck(data, checked) {
  const item = {
    id: data.id,
    name: data.label,
    type: 'department'
  }
  if (checked) {
    recipientSelection.value.push(item)
  } else {
    const idx = recipientSelection.value.findIndex(r => r.id === data.id && r.type === 'department')
    if (idx > -1) {
      recipientSelection.value.splice(idx, 1)
    }
  }
}

function handleUserCheck(user) {
  const item = { id: user.id, name: user.name, type: 'user' }
  if (user.selected) {
    recipientSelection.value.push(item)
  } else {
    const idx = recipientSelection.value.findIndex(r => r.id === user.id)
    if (idx > -1) {
      recipientSelection.value.splice(idx, 1)
    }
  }
}

function handleRoleCheck(role) {
  const item = { id: role.id, name: role.name, type: 'role' }
  if (role.selected) {
    recipientSelection.value.push(item)
  } else {
    const idx = recipientSelection.value.findIndex(r => r.id === role.id && r.type === 'role')
    if (idx > -1) {
      recipientSelection.value.splice(idx, 1)
    }
  }
}

function removeRecipientSelection(index) {
  const item = recipientSelection.value[index]
  if (item.type === 'user') {
    const user = userList.value.find(u => u.id === item.id)
    if (user) user.selected = false
  } else if (item.type === 'role') {
    const role = roleList.value.find(r => r.id === item.id)
    if (role) role.selected = false
  }
  recipientSelection.value.splice(index, 1)
}

function confirmRecipientSelection() {
  composeForm.recipients = recipientSelection.value.map(r => ({ id: r.id, name: r.name, type: r.type }))
  recipientDialogVisible.value = false
  recipientSelection.value = []
  userList.value.forEach(u => u.selected = false)
  roleList.value.forEach(r => r.selected = false)
  userPageNum.value = 1
}

function sendMessage() {
  if (!composeForm.recipients.length) {
    ElMessage.warning('请选择收件人')
    return
  }
  if (!composeForm.subject) {
    ElMessage.warning('请输入消息主题')
    return
  }
  if (!composeForm.content) {
    ElMessage.warning('请输入消息内容')
    return
  }
  ElMessage.success('消息发送成功')
  switchTab('sent')
}

function showTimingDialog() {
  // 验证是否有收件人
  if (composeForm.recipients.length === 0) {
    ElMessage.warning('请先选择收件人')
    return
  }
  if (!composeForm.subject.trim()) {
    ElMessage.warning('请输入消息主题')
    return
  }
  if (!composeForm.content.trim()) {
    ElMessage.warning('请输入消息内容')
    return
  }

  // 默认设置为30分钟后
  const now = new Date()
  scheduledSendTime.value = new Date(now.getTime() + 30 * 60 * 1000)
  timingDialogVisible.value = true
}

// 禁用过去的日期
function disabledDate(time) {
  return time.getTime() < Date.now() - 8.64e7 // 不能选择昨天及以前的日期
}

// 默认时间设置为当前时间
const defaultTime = new Date()

// 快捷设置时间
function setQuickTime(minutes) {
  const now = new Date()
  scheduledSendTime.value = new Date(now.getTime() + minutes * 60 * 1000)
}

// 确认定时发送
function confirmScheduledSend() {
  if (!scheduledSendTime.value) {
    ElMessage.warning('请选择发送时间')
    return
  }

  const selectedTime = new Date(scheduledSendTime.value)
  const now = new Date()

  if (selectedTime <= now) {
    ElMessage.warning('发送时间必须晚于当前时间')
    return
  }

  // 关闭对话框并执行发送
  timingDialogVisible.value = false
  handleSendMessage(true, selectedTime)
}

function showTemplateDialog() {
  templateDialogVisible.value = true
  loadTemplates()
}

function loadTemplates() {
  templateLoading.value = true
  listTemplates().then(response => {
    templateLoading.value = false
    let data = []

    // 兼容不同响应格式
    if (response.code === 200 || !response.code) {
      if (response.rows && Array.isArray(response.rows)) {
        data = response.rows
      } else if (response.data) {
        data = Array.isArray(response.data) ? response.data : (response.data.rows || [])
      } else if (Array.isArray(response)) {
        data = response
      }
    }

    // 数据标准化处理
    templateList.value = data.map(tpl => ({
      id: tpl.id,
      configName: tpl.configName || tpl.name || '未命名模板',
      configValue: tpl.configValue || tpl.subject || '',
      templateContent: tpl.templateContent || tpl.content || '',
      priority: tpl.priority || 'normal',
      messageType: tpl.messageType || tpl.configType || 'work',
      createTime: tpl.createTime || tpl.create_time || ''
    }))

    if (templateList.value.length === 0) {
      ElMessage.info('暂无可用模板')
    }
  }).catch(error => {
    templateLoading.value = false
    templateList.value = []
    console.error('加载模板失败:', error)
    ElMessage.error('加载模板失败，请稍后重试')
  })
}

function applyTemplate(tpl) {
  if (!tpl) {
    ElMessage.warning('模板数据无效')
    return
  }

  // 使用模板配置值填充主题
  if (tpl.configValue) {
    composeForm.subject = tpl.configValue
  } else if (tpl.subject) {
    composeForm.subject = tpl.subject
  }

  // 使用模板内容填充消息内容
  if (tpl.templateContent) {
    composeForm.content = tpl.templateContent
  } else if (tpl.content) {
    composeForm.content = tpl.content
  }

  // 使用模板优先级
  if (tpl.priority) {
    composeForm.priority = tpl.priority
  }

  // 使用模板消息类型
  if (tpl.configType || tpl.messageType) {
    composeForm.type = tpl.configType || tpl.messageType
  }

  templateDialogVisible.value = false
  ElMessage.success('已应用模板：' + (tpl.configName || tpl.name || '未命名模板'))
}

// 预览模板详情
function previewTemplateDetail(tpl) {
  if (!tpl) return

  const priorityText = tpl.priority === 'urgent' ? '紧急' : (tpl.priority === 'important' ? '重要' : '普通')
  const typeText = tpl.messageType === 'system' ? '系统通知' : (tpl.messageType === 'work' ? '工作消息' : '个人消息')

  ElMessageBox.alert(
    `<div style="text-align: left;">
      <p><strong>模板名称：</strong>${tpl.configName || tpl.name || '未命名'}</p>
      <p><strong>优先级：</strong>${priorityText}</p>
      <p><strong>消息类型：</strong>${typeText}</p>
      ${tpl.configValue ? `<p><strong>主题：</strong>${tpl.configValue}</p>` : ''}
      <p><strong>内容：</strong></p>
      <div style="padding: 10px; background: #f5f7fa; border-radius: 4px; margin-top: 8px; white-space: pre-wrap;">${tpl.templateContent || tpl.content || '无内容'}</div>
      ${tpl.createTime ? `<p style="margin-top: 10px; font-size: 12px; color: #909399;">创建时间：${formatTime(tpl.createTime)}</p>` : ''}
    </div>`,
    '模板详情',
    {
      confirmButtonText: '确定',
      dangerouslyUseHTMLString: true
    }
  )
}

// ==================== 模板管理CRUD ====================

function showTemplateManageDialog() {
  templateManageVisible.value = true
  loadTemplateManageList()
}

function loadTemplateManageList() {
  templateManageLoading.value = true
  listMessageTemplates({ pageNum: 1, pageSize: 999 }).then(response => {
    templateManageLoading.value = false
    if (response.rows) {
      templateManageList.value = response.rows
    } else if (Array.isArray(response)) {
      templateManageList.value = response
    } else {
      templateManageList.value = []
    }
  }).catch(() => {
    templateManageLoading.value = false
    templateManageList.value = []
    ElMessage.error('加载模板列表失败')
  })
}

function resetTemplateForm() {
  templateFormData.value = {
    id: undefined,
    configName: undefined,
    configValue: undefined,
    templateContent: undefined,
    messageType: 'work',
    priority: 'normal',
    status: '0',
    remark: undefined
  }
}

function handleAddTemplate() {
  resetTemplateForm()
  templateFormTitle.value = '新增消息模板'
  templateFormVisible.value = true
}

function handleEditTemplate(row) {
  if (row.id) {
    getMessageTemplate(row.id).then(response => {
      const data = response.data || response
      templateFormData.value = {
        id: data.id,
        configName: data.configName,
        configValue: data.configValue,
        templateContent: data.templateContent,
        messageType: data.messageType || data.configType || 'work',
        priority: data.priority || 'normal',
        status: data.status || '0',
        remark: data.remark
      }
      templateFormTitle.value = '修改消息模板'
      templateFormVisible.value = true
    }).catch(() => {
      ElMessage.error('获取模板详情失败')
    })
  }
}

function submitTemplateForm() {
  if (!templateFormRef.value) return
  templateFormRef.value.validate(valid => {
    if (!valid) return
    const formData = { ...templateFormData.value }
    // 映射前端的 messageType 到后端的 configType
    formData.configType = formData.messageType
    // 生成唯一的 configKey
    if (!formData.configKey) {
      formData.configKey = 'template_' + Date.now()
    }
    delete formData.messageType
    if (formData.id) {
      updateMessageTemplate(formData).then(() => {
        ElMessage.success('修改成功')
        templateFormVisible.value = false
        loadTemplateManageList()
      }).catch(() => {
        ElMessage.error('修改失败')
      })
    } else {
      addMessageTemplate(formData).then(() => {
        ElMessage.success('新增成功')
        templateFormVisible.value = false
        loadTemplateManageList()
      }).catch(() => {
        ElMessage.error('新增失败')
      })
    }
  })
}

function handleDeleteTemplate(row) {
  ElMessageBox.confirm('确认删除模板"' + row.configName + '"吗？', '确认删除', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    deleteMessageTemplate(row.id).then(() => {
      ElMessage.success('删除成功')
      loadTemplateManageList()
    }).catch(() => {
      ElMessage.error('删除失败')
    })
  }).catch(() => {})
}

function handleCopyTemplate(row) {
  ElMessageBox.confirm('确认复制模板"' + row.configName + '"吗？', '确认复制', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'info'
  }).then(() => {
    copyMessageTemplate(row.id).then(() => {
      ElMessage.success('复制成功')
      loadTemplateManageList()
    }).catch(() => {
      ElMessage.error('复制失败')
    })
  }).catch(() => {})
}

function handleTemplateStatusChange(row) {
  let text = row.status === '0' ? '启用' : '禁用'
  ElMessageBox.confirm('确认' + text + '模板"' + row.configName + '"吗？', '状态变更', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    toggleMessageTemplateStatus(row.id, row.status).then(() => {
      ElMessage.success(text + '成功')
    }).catch(() => {
      row.status = row.status === '0' ? '1' : '0'
      ElMessage.error(text + '失败')
    })
  }).catch(() => {
    row.status = row.status === '0' ? '1' : '0'
  })
}

function markAsRead() {
  const checkedMessages = messages.value.filter(m => m.checked)
  if (!checkedMessages.length) {
    ElMessage.warning('请选择消息')
    return
  }

  // 获取选中消息的 ID 列表
  const ids = checkedMessages.map(m => m.id).join(',')

  loading.value = true
  apiMarkAsRead(ids).then(response => {
    loading.value = false
    if (response.code === 200 || !response.code) {
      // 更新前端状态
      checkedMessages.forEach(m => m.isRead = true)
      ElMessage.success('已标记为已读')
      // 重新加载统计信息
      loadStats()
    } else {
      ElMessage.error(response.msg || '操作失败')
    }
  }).catch(() => {
    loading.value = false
    ElMessage.error('标记已读失败')
  })
}

function toggleStar() {
  const checkedMessages = messages.value.filter(m => m.checked)
  if (!checkedMessages.length) {
    ElMessage.warning('请选择消息')
    return
  }

  // 对每条选中的消息分别调用 API
  loading.value = true
  const promises = checkedMessages.map(m => {
    const newStarred = !m.isStarred
    return apiStarMessage(m.id, newStarred).then(response => {
      if (response.code === 200 || !response.code) {
        // 更新前端状态
        m.isStarred = newStarred
      }
    })
  })

  Promise.all(promises).then(() => {
    loading.value = false
    ElMessage.success('星标状态已切换')
    // 重新加载统计信息
    loadStats()
  }).catch(() => {
    loading.value = false
    ElMessage.error('星标操作失败')
  })
}

function moveToTrash() {
  const checkedMessages = messages.value.filter(m => m.checked)
  if (!checkedMessages.length) {
    ElMessage.warning('请选择消息')
    return
  }
  const ids = checkedMessages.map(m => m.id)
  loading.value = true
  apiDeleteMessage(ids).then(response => {
    loading.value = false
    if (response.code === 200 || !response.code) {
      ElMessage.success('已移至垃圾箱')
      loadInboxMessages()
    } else {
      ElMessage.error(response.msg || '操作失败')
    }
  }).catch(() => {
    loading.value = false
    ElMessage.error('移至垃圾箱失败')
  })
}

function replyMessage(msg) {
  selectedMessage.value = msg
  activeTab.value = 'compose'
}

function forwardMessage(msg) {
  ElMessage.info('转发功能开发中')
}

function toggleMessageStar(msg) {
  const newStarred = !msg.isStarred
  apiStarMessage(msg.id, newStarred).then(response => {
    if (response.code === 200 || !response.code) {
      msg.isStarred = newStarred
      ElMessage.success(newStarred ? '已添加星标' : '已取消星标')
      // 重新加载统计信息
      loadStats()
    } else {
      ElMessage.error(response.msg || '操作失败')
    }
  }).catch(() => {
    ElMessage.error('星标操作失败')
  })
}

function deleteMessage(msg) {
  handleDeleteMessage(msg)
}

function sendReply() {
  ElMessage.success('回复发送成功')
  replyContent.value = ''
}

function viewSentDetail(row) {
  if (!row || !row.id) {
    ElMessage.warning('无效的消息数据')
    return
  }
  loading.value = true
  getMessage(row.id).then(response => {
    loading.value = false
    if (response.code === 200 || !response.code) {
      const messageData = response.data || response

      // 处理附件信息（从 params.attachments 中提取）
      if (messageData.params && messageData.params.attachments) {
        messageData.attachments = messageData.params.attachments
      } else {
        messageData.attachments = []
      }

      // 处理收件人信息（从 params.recipients 中提取，如果存在）
      if (messageData.params && messageData.params.recipients) {
        messageData.recipients = messageData.params.recipients
      } else if (!messageData.recipients || !Array.isArray(messageData.recipients)) {
        // 如果 recipients 不存在或不是数组，初始化为空数组
        messageData.recipients = []
      }

      console.log('[viewSentDetail] Loaded message data:', {
        id: messageData.id,
        subject: messageData.subject,
        hasRecipients: !!messageData.recipients,
        recipientsLength: messageData.recipients?.length,
        firstRecipient: messageData.recipients?.[0]
      })

      selectedSentMessage.value = messageData
      sentDetailTab.value = 'detail'
    } else {
      ElMessage.error(response.msg || '获取消息详情失败')
    }
  }).catch(() => {
    loading.value = false
    ElMessage.error('获取消息详情失败')
  })
}

function copyToDraft(row) {
  if (!row || !row.id) {
    ElMessage.warning('无效的消息数据')
    return
  }
  loading.value = true

  // 构建收件人数据
  const recipients = []
  if (row.recipients && Array.isArray(row.recipients)) {
    row.recipients.forEach(r => {
      if (r.recipientId) {
        recipients.push({
          recipientId: r.recipientId,
          recipientName: r.recipientName,
          recipientType: r.recipientType || 'user'
        })
      }
    })
  }

  apiSaveDraft({
    recipients: recipients,
    subject: row.subject || '',
    content: row.content || '',
    priority: row.priority || 'normal',
    messageType: row.messageType || 'work'
  }).then(response => {
    loading.value = false
    if (response.code === 200 || !response.code) {
      ElMessage.success('已复制为草稿')
      switchTab('drafts')
    } else {
      ElMessage.error(response.msg || '复制草稿失败')
    }
  }).catch(() => {
    loading.value = false
    ElMessage.error('复制草稿失败')
  })
}

function recallMessage(row) {
  ElMessage.success('已撤回消息')
}

function emptyTrash() {
  ElMessageBox.confirm('确定要清空垃圾箱吗？此操作不可恢复。', '清空确认', {
    confirmButtonText: '确定清空',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    loading.value = true
    apiEmptyTrash().then(response => {
      loading.value = false
      if (response.code === 200 || !response.code) {
        ElMessage.success('垃圾箱已清空')
        loadTrash()
      } else {
        ElMessage.error(response.msg || '清空失败')
      }
    }).catch(() => {
      loading.value = false
      ElMessage.error('清空垃圾箱失败')
    })
  }).catch(() => {})
}

function restoreAll() {
  if (trashMessages.value.length === 0) {
    ElMessage.info('垃圾箱已空')
    return
  }
  ElMessageBox.confirm('确定要恢复全部消息吗？', '恢复确认', {
    confirmButtonText: '确定恢复',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    const ids = trashMessages.value.map(m => m.id).filter(Boolean)
    if (ids.length === 0) return
    loading.value = true
    apiRestoreMessage(ids).then(response => {
      loading.value = false
      if (response.code === 200 || !response.code) {
        ElMessage.success('已恢复全部')
        loadTrash()
      } else {
        ElMessage.error(response.msg || '恢复失败')
      }
    }).catch(() => {
      loading.value = false
      ElMessage.error('恢复全部失败')
    })
  }).catch(() => {})
}

function restoreMessage(row) {
  if (!row || !row.id) return
  ElMessageBox.confirm('确定要恢复此消息吗？', '恢复确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    loading.value = true
    apiRestoreMessage([row.id]).then(response => {
      loading.value = false
      if (response.code === 200 || !response.code) {
        ElMessage.success('已恢复')
        loadTrash()
      } else {
        ElMessage.error(response.msg || '恢复失败')
      }
    }).catch(() => {
      loading.value = false
      ElMessage.error('恢复失败')
    })
  }).catch(() => {})
}

function permanentDelete(row) {
  if (!row || !row.id) return
  ElMessageBox.confirm('确定要永久删除此消息吗？此操作不可恢复。', '永久删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    loading.value = true
    apiDeleteForever([row.id]).then(response => {
      loading.value = false
      if (response.code === 200 || !response.code) {
        ElMessage.success('已永久删除')
        loadTrash()
      } else {
        ElMessage.error(response.msg || '删除失败')
      }
    }).catch(() => {
      loading.value = false
      ElMessage.error('永久删除失败')
    })
  }).catch(() => {})
}

function handleInboxSearch() {
  pageNum.value = 1
  loadInboxMessages()
}

function resetInboxFilters() {
  searchKeyword.value = ''
  filterType.value = ''
  filterPriority.value = ''
  filterDate.value = ''
  currentFilter.value = ''
  pageNum.value = 1
  loadInboxMessages()
}

// 数据加载方法
function loadInboxMessages() {
  loading.value = true
  const params = {
    pageNum: pageNum.value,
    pageSize: pageSize.value,
    subject: searchKeyword.value,
    messageType: filterType.value,
    priority: filterPriority.value,
    filter: currentFilter.value
  }
  // 处理日期范围 - 转换为 YYYY-MM-DD 格式
  if (filterDate.value && Array.isArray(filterDate.value) && filterDate.value.length === 2) {
    const formatDate = (date) => {
      if (!date) return ''
      const d = new Date(date)
      const year = d.getFullYear()
      const month = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      return `${year}-${month}-${day}`
    }
    params.params = {
      beginTime: formatDate(filterDate.value[0]),
      endTime: formatDate(filterDate.value[1])
    }
  }
  listInbox(params).then(response => {
    loading.value = false
    // 兼容不同响应格式：拦截器处理后 response 为 {code, rows, total} 或 {data: {rows}}
    let data = []
    if (response.rows && Array.isArray(response.rows)) {
      data = response.rows
    } else if (response.data) {
      data = Array.isArray(response.data) ? response.data : (response.data.rows || [])
    } else if (Array.isArray(response)) {
      data = response
    }
    messages.value = data
    inboxTotal.value = response.total || (response.data?.total || 0)
    // 批量查询工作流消息的实例当前状态
    refreshWorkflowStatus(data)
  }).catch(() => {
    messages.value = []
    loading.value = false
  })
}

function handleInboxPageChange(page) {
  pageNum.value = page
  loadInboxMessages()
}

/** 批量查询任务是否待办（检查具体任务状态，而非实例状态） */
function refreshWorkflowStatus(messages) {
  if (!messages || messages.length === 0) return
  // 收集所有工作流消息的taskId
  const taskIds = []
  messages.forEach((msg) => {
    if (msg.bizType !== 'workflow' || !msg.bizData) return
    try {
      const bizData = typeof msg.bizData === 'string' ? JSON.parse(msg.bizData) : msg.bizData
      if (bizData.taskId) {
        taskIds.push(bizData.taskId)
      }
    } catch (e) {}
  })
  if (taskIds.length === 0) return
  // 去重
  const uniqueIds = [...new Set(taskIds)]
  batchTaskStatus(uniqueIds).then(response => {
    const map = response.data || response || {}
    taskPendingMap.value = { ...taskPendingMap.value, ...map }
  }).catch(() => {
    // 静默失败，不影响消息列表显示
  })
}

/** 判断是否为工作流消息 - 只有待办任务才显示"办理"按钮 */
function isWorkflowMessage(msg) {
  if (!msg) return false
  if (msg.bizType !== 'workflow') return false
  // 解析bizData获取taskId
  let taskId = null
  if (msg.bizData) {
    try {
      const bizData = typeof msg.bizData === 'string' ? JSON.parse(msg.bizData) : msg.bizData
      taskId = bizData.taskId
    } catch (e) {
      console.error('解析bizData失败', e)
    }
  }
  if (!taskId) return false
  // 从动态缓存中获取任务待办状态：true=待办可办理, false=已办理不可办理
  // 动态查询未完成时（undefined），默认不可办理，避免快照状态误判
  return taskPendingMap.value[taskId] === true
}

/** 办理工作流任务 */
function handleFlowTask(msg) {
  console.log('办理工作流任务', msg)
  if (!msg) return
  let bizData = {}
  if (msg.bizData) {
    try {
      bizData = typeof msg.bizData === 'string' ? JSON.parse(msg.bizData) : msg.bizData
    } catch (e) {
      console.error('解析bizData失败', e)
    }
  }
  const taskId = bizData.taskId
  const businessId = bizData.businessId
  const formPath = bizData.formPath
  const formCustom = bizData.formCustom

  if (!taskId) {
    ElMessage.warning('未找到关联的任务ID')
    return
  }

  flowTaskId.value = String(taskId)
  flowBusinessId.value = businessId || ''
  flowShowAnyNode.value = false

  // 确定表单路径和组件类型（参考 todo/index.vue handle 方法）
  if (!formPath) {
    bizData.formPath = 'system/leave/approve.vue'
  }
  if (businessId && businessId.includes(':')) {
    // 低代码页面
    flowFormPath.value = bizData.formPath
    flowApproveComponent.value = defineAsyncComponent(() => import('@/views/pc/lowCode/approve/index.vue'))
  } else if (formCustom == 'N') {
    // 传统自定义表单
    const path = `../../../${bizData.formPath}`
    if (modules[path]) {
      flowApproveComponent.value = defineAsyncComponent(modules[path])
    }
  } else if (formCustom === 'Y') {
    // 表单设计器
    flowFormPath.value = bizData.formPath
    flowApproveComponent.value = defineAsyncComponent(() => import('@/views/pc/form/definition/formDialog.vue'))
  }
}

function loadSentMessages() {
  loading.value = true
  const params = {
    pageNum: sentPageNum.value,
    pageSize: sentPageSize.value,
    keyword: sentSearchKeyword.value,
    type: sentFilterType.value,
    priority: sentFilterPriority.value,
    status: sentFilterStatus.value
  }

  // 处理日期范围 - 转换为 YYYY-MM-DD 格式
  if (sentFilterDate.value && Array.isArray(sentFilterDate.value) && sentFilterDate.value.length === 2) {
    const formatDate = (date) => {
      if (!date) return ''
      const d = new Date(date)
      const year = d.getFullYear()
      const month = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      return `${year}-${month}-${day}`
    }
    params.params = {
      beginTime: formatDate(sentFilterDate.value[0]),
      endTime: formatDate(sentFilterDate.value[1])
    }
  }

  // 过滤空值参数
  const filteredParams = {}
  for (const key in params) {
    const value = params[key]
    if (value !== undefined && value !== null && value !== '') {
      // 对于 params 对象，检查是否为空对象
      if (key === 'params' && typeof value === 'object') {
        if (Object.keys(value).length > 0) {
          filteredParams[key] = value
        }
      } else if (!Array.isArray(value) || value.length > 0) {
        filteredParams[key] = value
      }
    }
  }
  listSent(filteredParams).then(response => {
    loading.value = false
    if (response.code === 200 || !response.code) {
      const rows = response.rows || response.data || []
      sentTotal.value = response.total || (response.data?.total || 0)
      sentMessages.value = Array.isArray(rows) ? rows : []
    } else {
      sentMessages.value = []
    }
  }).catch(() => {
    sentMessages.value = []
    loading.value = false
  })
}

function handleSentPageChange(page) {
  sentPageNum.value = page
  loadSentMessages()
}

function handleDraftSearch() {
  draftPageNum.value = 1
  loadDrafts()
}

function handleDeleteDraft(row) {
  if (!row || !row.id) return
  ElMessageBox.confirm('确定要删除草稿「' + (row.subject || '无主题') + '」吗？删除后将进入垃圾箱。', '删除确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    apiDeleteMessage([row.id]).then(response => {
      if (response.code === 200 || !response.code) {
        ElMessage.success('草稿已移至垃圾箱')
        loadDrafts()
      } else {
        ElMessage.error(response.msg || '删除失败')
      }
    }).catch(() => {
      ElMessage.error('删除失败')
    })
  }).catch(() => {
    // 用户取消操作
  })
}

function handleDeleteAllDrafts() {
  if (draftList.value.length === 0) {
    ElMessage.info('草稿箱已空')
    return
  }
  ElMessageBox.confirm('确定要清空所有草稿吗？删除后将进入垃圾箱。', '清空确认', {
    confirmButtonText: '确定清空',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    const ids = draftList.value.map(d => d.id).filter(Boolean)
    if (ids.length === 0) return
    apiDeleteMessage(ids).then(response => {
      if (response.code === 200 || !response.code) {
        ElMessage.success('草稿已全部移至垃圾箱')
        loadDrafts()
      } else {
        ElMessage.error(response.msg || '清空失败')
      }
    }).catch(() => {
      ElMessage.error('清空草稿失败')
    })
  }).catch(() => {
    // 用户取消
  })
}

function editDraft(draft) {
  // 记录正在编辑的草稿ID
  editingDraftId.value = draft.id

  composeForm.subject = draft.subject || ''
  composeForm.content = draft.content || ''
  composeForm.priority = draft.priority || 'normal'
  composeForm.type = draft.messageType || 'work'

  // 转换收件人格式
  if (draft.recipients && Array.isArray(draft.recipients)) {
    composeForm.recipients = draft.recipients
      .map(r => ({
        id: r.recipientId,
        name: r.recipientName,
        type: r.recipientType || 'user'
      }))
      .filter(r => r.id && r.name)
  } else {
    composeForm.recipients = []
  }

  // 加载附件信息
  if (draft.params && draft.params.attachments && Array.isArray(draft.params.attachments)) {
    composeForm.attachments = draft.params.attachments.map(att => ({
      id: att.id,
      name: att.fileName,
      path: att.filePath,
      size: att.fileSize,
      type: att.fileType
    }))
    // 同步到 uploadFileList（用于 el-upload 显示）
    uploadFileList.value = draft.params.attachments.map(att => ({
      name: att.fileName,
      size: att.fileSize,
      status: 'success',
      uid: att.id
    }))
  } else {
    composeForm.attachments = []
    uploadFileList.value = []
  }

  activeTab.value = 'compose'
}

// 立即发送定时消息
function sendNow(draft) {
  ElMessageBox.confirm('确认立即发送该消息吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    loading.value = true
    // 编辑草稿，清除定时时间后发送
    editingDraftId.value = draft.id
    composeForm.subject = draft.subject || ''
    composeForm.content = draft.content || ''
    composeForm.priority = draft.priority || 'normal'
    composeForm.type = draft.messageType || 'work'

    if (draft.recipients && Array.isArray(draft.recipients)) {
      composeForm.recipients = draft.recipients
        .map(r => ({
          id: r.recipientId,
          name: r.recipientName,
          type: r.recipientType || 'user'
        }))
        .filter(r => r.id && r.name)
    } else {
      composeForm.recipients = []
    }

    if (draft.params && draft.params.attachments && Array.isArray(draft.params.attachments)) {
      composeForm.attachments = draft.params.attachments.map(att => ({
        id: att.id,
        name: att.fileName,
        path: att.filePath,
        size: att.fileSize,
        type: att.fileType
      }))
      uploadFileList.value = draft.params.attachments.map(att => ({
        name: att.fileName,
        size: att.fileSize,
        status: 'success',
        uid: att.id
      }))
    } else {
      composeForm.attachments = []
      uploadFileList.value = []
    }

    // 直接调用发送，不设置定时时间
    handleSendMessage(false, null)
  }).catch(() => {})
}

// 获取消息详情（用于从草稿箱点击查看详情）
function getMessageDetail(id) {
  return new Promise((resolve, reject) => {
    getMessage(id).then(response => {
      resolve(response.data || response)
    }).catch(err => reject(err))
  })
}

function handleSentSearch() {
  sentPageNum.value = 1
  loadSentMessages()
}

function resetSentFilters() {
  sentSearchKeyword.value = ''
  sentFilterType.value = ''
  sentFilterPriority.value = ''
  sentFilterDate.value = ''
  sentFilterStatus.value = ''
  sentPageNum.value = 1
  loadSentMessages()
}

function handleTrashSearch() {
  trashPageNum.value = 1
  loadTrash()
}

function handleTrashPageChange(page) {
  trashPageNum.value = page
  loadTrash()
}

function loadDrafts() {
  loading.value = true
  listDrafts({
    pageNum: draftPageNum.value,
    pageSize: draftPageSize.value,
    searchKeyword: draftSearchKeyword.value || undefined
  }).then(response => {
    loading.value = false
    if (response.code === 200 || !response.code) {
      const rows = response.rows || response.data || []
      draftTotal.value = response.total || 0
      draftList.value = Array.isArray(rows) ? rows : []
    } else {
      draftList.value = []
    }
  }).catch(() => {
    draftList.value = []
    loading.value = false
  })
}

function loadTrash() {
  loading.value = true
  listTrash({
    pageNum: trashPageNum.value,
    pageSize: trashPageSize.value,
    keyword: trashSearchKeyword.value || undefined
  }).then(response => {
    loading.value = false
    if (response.code === 200 || !response.code) {
      const rows = response.rows || response.data || []
      trashTotal.value = response.total || 0
      trashMessages.value = Array.isArray(rows) ? rows : []
    } else {
      trashMessages.value = []
    }
  }).catch(() => {
    trashMessages.value = []
    loading.value = false
  })
}

function loadStats() {
  getStats().then(response => {
    const stats = response.data || response || {}
    statsData.value = {
      unread: stats.unreadCount || stats.unread || 0,
      starred: stats.starredCount || stats.starred || 0,
      today: stats.todayCount || stats.today || 0
    }
  }).catch(() => {
    statsData.value = { unread: 0, starred: 0, today: 0 }
  })
}

function loadDepartments() {
  listDepartments().then(response => {
    let data = []
    if (response.data) {
      data = Array.isArray(response.data) ? response.data : (response.data || [])
    } else if (Array.isArray(response)) {
      data = response
    }
    departmentTree.value = data
  }).catch(() => {
    departmentTree.value = []
  })
}

function loadUsers() {
  listUsers({
    pageNum: userPageNum.value,
    pageSize: userPageSize.value
  }).then(response => {
    if (response.code === 200 || !response.code) {
      // TableDataInfo 响应格式: {code, rows, total}
      const rows = response.rows || response.data || []
      userTotal.value = response.total || 0
      const rawList = Array.isArray(rows) ? rows : []

      // 保留已选中的状态
      const selectedIds = new Set(recipientSelection.value.filter(r => r.type === 'user').map(r => r.id))
      userList.value = rawList.map(u => ({
        id: u.userId || u.id,
        name: u.userName || u.nickName || u.name,
        department: u.dept?.deptName || u.deptName || '',
        selected: selectedIds.has(u.userId || u.id)
      }))
    }
  }).catch(() => {})
}

function handleUserPageChange(page) {
  userPageNum.value = page
  loadUsers()
}

function loadRoles() {
  listRoles().then(response => {
    let data = []
    if (response.data) {
      data = Array.isArray(response.data) ? response.data : (response.data || [])
    } else if (Array.isArray(response)) {
      data = response
    }
    roleList.value = data.map(r => ({
      id: r.roleId || r.id,
      name: r.roleName || r.name,
      roleKey: r.roleKey || '',
      selected: false
    }))
  }).catch(() => {
    roleList.value = []
  })
}

// 操作方法修改
function handleSendMessage(isScheduled = false, scheduledTime = null) {
  if (!composeForm.recipients.length) {
    ElMessage.warning('请选择收件人')
    return
  }
  if (!composeForm.subject) {
    ElMessage.warning('请输入消息主题')
    return
  }
  if (!composeForm.content) {
    ElMessage.warning('请输入消息内容')
    return
  }

  loading.value = true
  const currentDraftId = editingDraftId.value

  // 先上传附件，再发送消息
  uploadAndSendMessage(currentDraftId, isScheduled, scheduledTime)
}

// 上传附件并发送消息
async function uploadAndSendMessage(currentDraftId, isScheduled = false, scheduledTime = null) {
  // 先上传所有需要上传的附件
  const attachmentPromises = []
  const attachments = []

  for (const att of composeForm.attachments) {
    if (!att.path && att.raw) {
      // 新文件，需要先上传到服务器
      const promise = uploadFile(att.raw).then(res => {
        const fileName = res.fileName || (res.data && res.data.fileName) || ''
        attachments.push({
          fileName: att.name,
          filePath: fileName,
          fileSize: att.size,
          fileType: att.type
        })
      }).catch(() => {
        throw new Error(`附件"${att.name}"上传失败`)
      })
      attachmentPromises.push(promise)
    } else if (att.path) {
      // 已有路径（从草稿编辑的场景）
      attachments.push({
        fileName: att.name,
        filePath: att.path,
        fileSize: att.size,
        fileType: att.type
      })
    }
  }

  try {
    // 等待所有文件上传完成
    await Promise.all(attachmentPromises)

    const messageData = {
      recipients: composeForm.recipients.map(r => ({
        recipientId: r.id,
        recipientName: r.name,
        recipientType: r.type || 'user'
      })),
      attachments: attachments,
      subject: composeForm.subject,
      content: composeForm.content,
      priority: composeForm.priority,
      messageType: composeForm.type
    }

    // 如果是定时发送，添加 scheduledSendTime 字段
    if (isScheduled && scheduledTime) {
      // 格式化为 yyyy-MM-dd HH:mm:ss
      const year = scheduledTime.getFullYear()
      const month = String(scheduledTime.getMonth() + 1).padStart(2, '0')
      const day = String(scheduledTime.getDate()).padStart(2, '0')
      const hours = String(scheduledTime.getHours()).padStart(2, '0')
      const minutes = String(scheduledTime.getMinutes()).padStart(2, '0')
      const seconds = String(scheduledTime.getSeconds()).padStart(2, '0')
      messageData.scheduledSendTime = `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
    }

    apiSendMessage(messageData).then(response => {
      if (response.code === 200 || !response.code) {
        if (isScheduled) {
          ElMessage.success('定时发送设置成功，消息已保存到草稿箱')
        } else {
          ElMessage.success('消息发送成功')
        }
        // 如果是从草稿编辑后发送，删除原草稿
        if (currentDraftId) {
          editingDraftId.value = null
          apiDeleteDraft(currentDraftId).catch(() => {})
        }
        composeForm.recipients = []
        composeForm.subject = ''
        composeForm.content = ''
        composeForm.priority = 'normal'
        composeForm.type = 'work'
        composeForm.attachments = []
        uploadFileList.value = []
        switchTab(isScheduled ? 'drafts' : 'sent')
      } else {
        ElMessage.error(response.msg || '发送失败')
      }
      loading.value = false
    }).catch(() => {
      loading.value = false
      ElMessage.error('发送失败')
    })
  } catch (e) {
    ElMessage.error(e.message || '附件上传失败')
    loading.value = false
  }
}

function handleReplyMessage(msg) {
  loading.value = true
  apiReplyMessage({
    messageId: msg.id,
    content: replyContent.value
  }).then(response => {
    if (response.code === 200 || !response.code) {
      ElMessage.success('回复成功')
      replyContent.value = ''
    } else {
      ElMessage.error(response.msg || '回复失败')
    }
    loading.value = false
  }).catch(() => {
    loading.value = false
    ElMessage.error('回复失败')
  })
}

function handleMarkAsRead() {
  const checkedMessages = messages.value.filter(m => m.checked)
  if (!checkedMessages.length) {
    ElMessage.warning('请选择消息')
    return
  }
  const ids = checkedMessages.map(m => m.id)
  loading.value = true
  apiMarkAsRead(ids).then(response => {
    if (response.code === 200 || !response.code) {
      checkedMessages.forEach(m => m.isRead = true)
      ElMessage.success('已标记为已读')
    }
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleStarMessage(msg) {
  loading.value = true
  apiStarMessage(msg.id, !msg.isStarred).then(response => {
    if (response.code === 200 || !response.code) {
      msg.isStarred = !msg.isStarred
    }
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleDeleteMessage(msg) {
  loading.value = true
  apiDeleteMessage([msg.id]).then(response => {
    if (response.code === 200 || !response.code) {
      ElMessage.success('已移至垃圾箱')
      loadInboxMessages()
    }
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleSaveDraft() {
  loading.value = true

  // 先上传附件，再保存草稿
  uploadAndSaveDraft()
}

// 上传附件并保存草稿
async function uploadAndSaveDraft() {
  // 先上传所有需要上传的附件
  const attachmentPromises = []
  const attachments = []

  for (const att of composeForm.attachments) {
    if (!att.path && att.raw) {
      // 新文件，需要先上传到服务器
      const promise = uploadFile(att.raw).then(res => {
        const fileName = res.fileName || (res.data && res.data.fileName) || ''
        attachments.push({
          fileName: att.name,
          filePath: fileName,
          fileSize: att.size,
          fileType: att.type
        })
      }).catch(() => {
        throw new Error(`附件"${att.name}"上传失败`)
      })
      attachmentPromises.push(promise)
    } else if (att.path) {
      // 已有路径（编辑草稿时附件已有路径）
      attachments.push({
        fileName: att.name,
        filePath: att.path,
        fileSize: att.size,
        fileType: att.type
      })
    }
  }

  try {
    // 等待所有文件上传完成
    await Promise.all(attachmentPromises)

    const data = {
      recipients: composeForm.recipients.map(r => ({
        recipientId: r.id,
        recipientName: r.name,
        recipientType: r.type || 'user'
      })),
      attachments: attachments,
      subject: composeForm.subject,
      content: composeForm.content,
      priority: composeForm.priority,
      messageType: composeForm.type
    }
    // 编辑草稿时带上ID，后端会更新而非新建
    if (editingDraftId.value) {
      data.id = editingDraftId.value
    }
    apiSaveDraft(data).then(response => {
      if (response.code === 200 || !response.code) {
        ElMessage.success('草稿保存成功')
        editingDraftId.value = null
        // 清空上传文件列表
        uploadFileList.value = []
        loadDrafts()
      } else {
        ElMessage.error(response.msg || '保存失败')
      }
      loading.value = false
    }).catch(() => {
      loading.value = false
      ElMessage.error('保存失败')
    })
  } catch (e) {
    ElMessage.error(e.message || '附件上传失败')
    loading.value = false
  }
}

function handleSmartReply(messageId) {
  loading.value = true
  apiSmartReply(messageId).then(response => {
    if (response.code === 200 || !response.code) {
      replyContent.value = response.data?.replyContent || ''
      ElMessage.info('智能回复已生成')
    }
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleOrganizeMessages() {
  loading.value = true
  apiOrganizeMessages().then(response => {
    if (response.code === 200 || !response.code) {
      ElMessage.success('消息整理完成')
    }
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

// 切换标签时重新加载数据
function switchTab(tab) {
  activeTab.value = tab
  selectedMessage.value = null
  pageNum.value = 1

  switch (tab) {
    case 'inbox':
      loadInboxMessages()
      break
    case 'sent':
      loadSentMessages()
      break
    case 'drafts':
      loadDrafts()
      break
    case 'trash':
      loadTrash()
      break
  }
}

// 搜索和筛选
function handleSearch() {
  pageNum.value = 1
  loadInboxMessages()
}

// 初始化
onMounted(() => {
  loadUserProfile()
  loadStats()
  loadDepartments()
  loadRoles()
  loadUsers()
  loadInboxMessages()
})

// 加载用户信息
function loadUserProfile() {
  getUserProfile().then(response => {
    if (response.code === 200 || !response.code) {
      const user = response.data || response
      currentUser.value = {
        name: user.userName || user.nickName || '用户',
        dept: (user.dept?.deptName || user.deptName || '未分配部门') + ' - ' + (user.postGroup || '')
      }
    }
  }).catch(() => {
    currentUser.value = { name: '未知用户', dept: '' }
  })
}

// 暴露统计数据
const statsData = ref({
  unread: 0,
  starred: 0,
  today: 0
})
const unreadCount = computed(() => statsData.value.unread || messages.value.filter(m => !m.isRead).length)
const starredCount = computed(() => statsData.value.starred || messages.value.filter(m => m.isStarred).length)
const todayCount = computed(() => statsData.value.today || 0)

// 弹窗中最多显示前10个已选收件人，避免列表过长
const displayedRecipients = computed(() => recipientSelection.value.slice(0, 10))
</script>

<style scoped>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

.page-container {
  display: flex;
  height: 100vh;
  width: 100%;
  overflow: hidden;
}

/* Scrollbar styling */
.scrollbar-thin::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.scrollbar-thin::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 3px;
}

.scrollbar-thin::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 3px;
}

.scrollbar-thin::-webkit-scrollbar-thumb:hover {
  background: #a1a1a1;
}

/* Left sidebar styles */
.left-sidebar {
  width: 280px;
  height: 100vh;
  background: #ffffff;
  border-right: 1px solid #e6e6e6;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.sidebar-header {
  padding: 20px;
  border-bottom: 1px solid #ebeef5;
}

.user-info {
  display: flex;
  align-items: center;
  margin-bottom: 15px;
}

.user-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 20px;
  margin-right: 12px;
}

.user-details {
  flex: 1;
}

.user-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
}

.user-dept {
  font-size: 12px;
  color: #909399;
}

.stats-cards {
  display: flex;
  justify-content: space-between;
  gap: 10px;
}

.stat-card {
  flex: 1;
  padding: 12px 8px;
  background: linear-gradient(to bottom, #f0f9eb, #f5f7fa);
  border-radius: 6px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.stat-card.active {
  background: linear-gradient(to bottom, #409eff, #66b1ff);
  color: white;
}

.stat-card.active .stat-label {
  color: rgba(255,255,255,0.9);
}

.stat-number {
  font-size: 20px;
  font-weight: 700;
  color: #303133;
  margin-bottom: 4px;
}

.stat-card.active .stat-number {
  color: white;
}

.stat-label {
  font-size: 12px;
  color: #909399;
}

/* Navigation tabs */
.nav-tabs {
  padding: 10px 0;
  border-bottom: 1px solid #ebeef5;
  flex-shrink: 0;
}

.nav-tab {
  display: flex;
  align-items: center;
  padding: 12px 20px;
  cursor: pointer;
  transition: all 0.3s;
  color: #606266;
  border-left: 3px solid transparent;
}

.nav-tab:hover {
  background-color: #f5f7fa;
  color: #409eff;
}

.nav-tab.active {
  background-color: #ecf5ff;
  color: #409eff;
  border-left-color: #409eff;
}

.nav-tab i {
  width: 20px;
  margin-right: 10px;
  text-align: center;
}

.nav-tab span {
  font-size: 14px;
}

/* Sidebar footer */
.sidebar-footer {
  flex: 1;
  overflow-y: auto;
  padding: 15px 0;
}

.panel {
  margin-bottom: 15px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 20px;
  cursor: pointer;
  transition: all 0.3s;
}

.panel-header:hover {
  background-color: #f5f7fa;
}

.panel-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  display: flex;
  align-items: center;
}

.panel-title i {
  margin-right: 8px;
  color: #409eff;
}

.panel-toggle {
  color: #909399;
  transition: transform 0.3s;
}

.panel-toggle.collapsed {
  transform: rotate(-90deg);
}

.panel-content {
  padding: 0 20px;
  max-height: 300px;
  overflow-y: auto;
  transition: all 0.3s;
}

.panel-content.collapsed {
  max-height: 0;
  padding: 0 20px;
  overflow: hidden;
}

.filter-group {
  margin-bottom: 15px;
}

.filter-group-title {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.filter-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.filter-tag {
  padding: 4px 10px;
  font-size: 12px;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
  background-color: #f4f4f5;
  color: #606266;
  border: 1px solid #dcdfe6;
}

.filter-tag:hover {
  color: #409eff;
  border-color: #409eff;
  background-color: #ecf5ff;
}

.filter-tag.active {
  color: #fff;
  background-color: #409eff;
  border-color: #409eff;
}



/* Right content area */
.right-content {
  flex: 1;
  height: 100vh;
  overflow-y: auto;
  background-color: #f5f7fa;
}

.content-wrapper {
  padding: 20px;
  min-height: 100%;
}

/* Section title styles */
.section-title {
  display: flex;
  align-items: center;
  padding: 12px 15px;
  background: linear-gradient(to right, #f0f9eb, #f5f7fa);
  border-radius: 6px 6px 0 0;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 15px;
}

.section-title i {
  color: #409eff;
  margin-right: 10px;
}

.section-title h3 {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.section-title .more-link {
  margin-left: auto;
  font-size: 13px;
  color: #909399;
  cursor: pointer;
  transition: color 0.3s;
}

.section-title .more-link:hover {
  color: #409eff;
}

.section-title .more-link i {
  margin-right: 5px;
}

/* Card styles */
.content-card {
  background: white;
  border-radius: 6px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  margin-bottom: 15px;
  overflow: hidden;
}

.content-card-header {
  padding: 15px 20px;
  background: linear-gradient(to right, #f0f9eb, #f5f7fa);
  border-bottom: 1px solid #ebeef5;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.content-card-header h4 {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  display: flex;
  align-items: center;
}

.content-card-header h4 i {
  margin-right: 8px;
  color: #409eff;
}

/* Inbox styles */
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 20px;
  background: white;
  border-radius: 6px;
  margin-bottom: 15px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.toolbar-left {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 15px;
  overflow-x: auto;
}

.search-box {
  width: 280px;
}

.filter-select {
  width: 140px;
}

.toolbar-right {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

/* Message cards */
.message-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.message-card {
  display: flex;
  align-items: flex-start;
  padding: 15px 20px;
  background: white;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s;
  border: 1px solid transparent;
}

.message-card:hover {
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  border-color: #409eff;
}

.message-card.active {
  border-color: #409eff;
  background-color: #ecf5ff;
}

.message-card.unread {
  background: linear-gradient(to right, #f0f9eb, #ffffff);
  border-left: 3px solid #67c23a;
}

.message-checkbox {
  margin-right: 15px;
  margin-top: 2px;
}

.message-avatar {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 16px;
  margin-right: 12px;
  flex-shrink: 0;
}

.message-content {
  flex: 1;
  min-width: 0;
}

.message-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.message-sender {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.message-card.unread .message-sender {
  font-weight: 700;
}

.message-time {
  font-size: 12px;
  color: #909399;
}

.message-subject {
  font-size: 14px;
  color: #303133;
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.message-card.unread .message-subject {
  font-weight: 600;
}

.message-summary {
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.message-footer {
  display: flex;
  align-items: center;
  gap: 15px;
}

.message-tags {
  display: flex;
  gap: 8px;
}

.message-tag {
  padding: 2px 8px;
  font-size: 11px;
  border-radius: 3px;
}

.tag-urgent {
  background-color: #f56c6c;
  color: white;
}

.tag-important {
  background-color: #e6a23c;
  color: white;
}

.tag-normal {
  background-color: #67c23a;
  color: white;
}

.tag-attachment {
  background-color: #409eff;
  color: white;
}

.message-actions {
  display: flex;
  gap: 10px;
  opacity: 0;
  transition: opacity 0.3s;
}

.message-card:hover .message-actions {
  opacity: 1;
}

.action-btn {
  padding: 4px 8px;
  font-size: 12px;
  border-radius: 3px;
  cursor: pointer;
  transition: all 0.3s;
}

.action-btn:hover {
  background-color: #409eff;
  color: white;
}

/* Detail panel */
.detail-panel {
  background: white;
  border-radius: 6px;
  margin-top: 15px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  overflow: hidden;
}

.detail-header {
  padding: 15px 20px;
  background: linear-gradient(to right, #f0f9eb, #f5f7fa);
  border-bottom: 1px solid #ebeef5;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.detail-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.detail-tabs {
  padding: 0 20px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
}

.detail-tabs .el-tabs__item {
  font-size: 14px;
}

.detail-content {
  padding: 20px;
  max-height: 400px;
  overflow-y: auto;
}

.detail-row {
  display: flex;
  margin-bottom: 15px;
}

.detail-label {
  width: 100px;
  color: #909399;
  font-size: 13px;
  flex-shrink: 0;
}

.detail-value {
  flex: 1;
  color: #303133;
  font-size: 13px;
}

.timeline {
  padding-left: 20px;
}

.timeline-item {
  position: relative;
  padding-bottom: 20px;
  padding-left: 20px;
  border-left: 2px solid #409eff;
}

.timeline-item:last-child {
  border-left: 2px solid transparent;
}

.timeline-dot {
  position: absolute;
  left: -6px;
  top: 0;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #409eff;
}

.timeline-time {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}

.timeline-content {
  font-size: 13px;
  color: #303133;
}

/* Compose form */
.compose-form {
  background: white;
  border-radius: 6px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.form-row {
  display: flex;
  margin-bottom: 20px;
  align-items: flex-start;
}

.form-label {
  width: 80px;
  padding-top: 6px;
  font-size: 14px;
  color: #606266;
  flex-shrink: 0;
}

.form-value {
  flex: 1;
}

.form-actions {
  display: flex;
  justify-content: center;
  gap: 15px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
  margin-top: 20px;
}

.compose-actions {
  display: flex;
  gap: 10px;
}

/* Sent items table */
.sent-table {
  background: white;
  border-radius: 6px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.sent-table .el-table {
  border-radius: 6px;
}

.status-badge {
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 12px;
}

.status-sent {
  background: #fdf6ec;
  color: #e6a23c;
}

.status-read {
  background: #f0f9eb;
  color: #67c23a;
}

.status-failed {
  background: #fef0f0;
  color: #f56c6c;
}

/* Draft cards */
.draft-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 15px;
}

.draft-card {
  background: white;
  border-radius: 6px;
  padding: 15px;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  border: 1px solid transparent;
}

.draft-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.draft-subject {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.draft-time {
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
}

.draft-time i {
  margin-right: 5px;
}

/* Trash table */
.trash-table {
  background: white;
  border-radius: 6px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  opacity: 0.9;
}

.trash-table .el-table {
  background: #fafafa;
}

.trash-table .el-table th {
  background: #f0f0f0;
}

/* Progress bar styles */
.progress-bar {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
}

.progress-step {
  flex: 1;
  text-align: center;
  position: relative;
}

.progress-dot {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #dcdfe6;
  margin: 0 auto 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 12px;
  position: relative;
  z-index: 1;
}

.progress-step.active .progress-dot {
  background: #409eff;
}

.progress-step.completed .progress-dot {
  background: #67c23a;
}

.progress-line {
  position: absolute;
  top: 12px;
  left: 50%;
  width: 100%;
  height: 2px;
  background: #dcdfe6;
}

.progress-step:not(:last-child) .progress-line {
  background: #67c23a;
}

.progress-label {
  font-size: 12px;
  color: #909399;
}

.progress-step.active .progress-label,
.progress-step.completed .progress-label {
  color: #303133;
  font-weight: 500;
}

/* Attachment list */
.attachment-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.attachment-item {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
}

.attachment-item:hover {
  background: #ecf5ff;
  color: #409eff;
}

.attachment-item i {
  margin-right: 8px;
  color: #409eff;
}

.attachment-download {
  margin-left: auto;
  margin-right: 0 !important;
  cursor: pointer;
  font-size: 13px;
  opacity: 0.6;
  transition: opacity 0.2s;
}

.attachment-download:hover {
  opacity: 1;
  color: #67c23a;
}

/* Empty state */
.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #909399;
}

.empty-state i {
  font-size: 48px;
  margin-bottom: 15px;
  color: #dcdfe6;
}

.empty-state p {
  font-size: 14px;
}

/* Recipient Modal Styles */
.recipient-modal-content {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.recipient-modal-body {
  display: flex;
  gap: 20px;
}

.recipient-section {
  flex: 1;
}

.recipient-selected-list {
  border-top: 1px solid #ebeef5;
  padding-top: 15px;
}

.recipient-modal-body .el-tree {
  border: none;
  padding: 0;
}

.recipient-modal-body .el-tree-node__content {
  height: 30px;
}

/* Template list styles */
.template-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 400px;
  overflow-y: auto;
}

.template-item {
  padding: 15px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.template-item:hover {
  background: #ffffff;
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
  transform: translateY(-2px);
}

.template-item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.template-item-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 6px;
}

.template-item-name i {
  color: #409eff;
}

.template-item-subject {
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
  padding-left: 20px;
}

.template-item-content {
  font-size: 13px;
  color: #909399;
  line-height: 1.6;
  padding-left: 20px;
  white-space: pre-wrap;
  word-break: break-word;
  max-height: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
}

/* ==================== 按钮统一样式优化 ==================== */

/* 默认尺寸按钮 */
:deep(.el-button) {
  min-height: 32px;
  padding: 8px 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 13px;
  border-radius: 4px;
  transition: all 0.28s ease;
}

/* small 尺寸按钮 */
:deep(.el-button--small) {
  min-height: 28px;
  padding: 5px 12px;
  font-size: 12px;
}

/* mini 尺寸按钮 */
:deep(.el-button--mini) {
  min-height: 24px;
  padding: 4px 10px;
  font-size: 12px;
}

/* 文字/链接类型按钮不设内边距限制 */
:deep(.el-button--text),
:deep(.el-button--link) {
  min-height: auto;
  padding: 2px 6px;
  border: none;
  background: transparent;
}

/* 按钮图标与文字对齐 */
:deep(.el-button i),
:deep(.el-button .el-icon) {
  margin-right: 3px;
  font-size: 14px;
  color: inherit;
  flex-shrink: 0;
}

:deep(.el-button--mini i),
:deep(.el-button--mini .el-icon) {
  font-size: 12px;
}

:deep(.el-button--small i),
:deep(.el-button--small .el-icon) {
  font-size: 13px;
}

/* 空图标按钮处理（仅图标的按钮） */
:deep(.el-button:not(.el-button--text):not(.el-button--link)) {
  white-space: nowrap;
  line-height: 1;
}

/* 操作栏按钮组间距统一 */
:deep(.toolbar) .el-button + .el-button {
  margin-left: 8px;
}

:deep(.form-actions) .el-button + .el-button {
  margin-left: 12px;
}

</style>
