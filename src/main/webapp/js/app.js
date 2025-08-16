/**
 * 用户管理系统前端JavaScript
 * 使用jQuery实现Ajax前后端交互
 */

$(document).ready(function() {
    console.log('用户管理系统已加载');
    
    // 页面加载时获取用户列表
    loadUserList();
    
    // 绑定事件处理器
    bindEventHandlers();
});

/**
 * 绑定所有事件处理器
 */
function bindEventHandlers() {
    // 用户表单提交
    $('#userForm').on('submit', handleUserFormSubmit);
    
    // 取消编辑按钮
    $('#cancelBtn').on('click', cancelEdit);
    
    // 刷新列表按钮
    $('#refreshBtn').on('click', loadUserList);
    
    // API测试按钮
    $('#testGetAll').on('click', testGetAllUsers);
    $('#testGetOne').on('click', testGetOneUser);
    $('#testCreate').on('click', testCreateUser);
    $('#testUpdate').on('click', testUpdateUser);
    $('#testDelete').on('click', testDeleteUser);
}

/**
 * 加载用户列表
 */
function loadUserList() {
    showLoading();
    
    $.ajax({
        url: '/api/user/',
        method: 'GET',
        dataType: 'json',
        success: function(response) {
            hideLoading();
            if (response.success) {
                renderUserTable(response.data);
                showMessage('用户列表加载成功', 'success');
            } else {
                showMessage('加载用户列表失败: ' + response.message, 'error');
                showNoData();
            }
        },
        error: function(xhr, status, error) {
            hideLoading();
            console.error('Ajax请求失败:', error);
            showMessage('网络请求失败，请检查服务器连接', 'error');
            showNoData();
        }
    });
}

/**
 * 渲染用户表格
 */
function renderUserTable(users) {
    const tbody = $('#userTableBody');
    tbody.empty();
    
    if (!users || users.length === 0) {
        showNoData();
        return;
    }
    
    $('#noDataIndicator').addClass('hidden');
    $('#userTable').removeClass('hidden');
    
    users.forEach(function(user) {
        const row = $(`
            <tr>
                <td>${user.id}</td>
                <td>${user.name}</td>
                <td>${user.email}</td>
                <td>${user.age}</td>
                <td>
                    <button class="btn btn-warning" onclick="editUser(${user.id})">编辑</button>
                    <button class="btn btn-danger" onclick="deleteUser(${user.id})">删除</button>
                </td>
            </tr>
        `);
        tbody.append(row);
    });
}

/**
 * 处理用户表单提交
 */
function handleUserFormSubmit(e) {
    e.preventDefault();
    
    const userId = $('#userId').val();
    const userData = {
        name: $('#userName').val().trim(),
        email: $('#userEmail').val().trim(),
        age: parseInt($('#userAge').val())
    };
    
    // 简单验证
    if (!userData.name || !userData.email || !userData.age) {
        showMessage('请填写完整的用户信息', 'error');
        return;
    }
    
    if (userId) {
        // 更新用户
        updateUser(userId, userData);
    } else {
        // 创建用户
        createUser(userData);
    }
}

/**
 * 创建用户
 */
function createUser(userData) {
    setFormLoading(true);
    
    $.ajax({
        url: '/api/user/',
        method: 'POST',
        contentType: 'application/json',
        data: JSON.stringify(userData),
        dataType: 'json',
        success: function(response) {
            setFormLoading(false);
            if (response.success) {
                showMessage('用户创建成功', 'success');
                resetUserForm();
                loadUserList();
            } else {
                showMessage('创建用户失败: ' + response.message, 'error');
            }
        },
        error: function(xhr, status, error) {
            setFormLoading(false);
            console.error('创建用户失败:', error);
            showMessage('创建用户失败，请检查网络连接', 'error');
        }
    });
}

/**
 * 更新用户
 */
function updateUser(userId, userData) {
    setFormLoading(true);
    
    $.ajax({
        url: '/api/user/' + userId,
        method: 'PUT',
        contentType: 'application/json',
        data: JSON.stringify(userData),
        dataType: 'json',
        success: function(response) {
            setFormLoading(false);
            if (response.success) {
                showMessage('用户更新成功', 'success');
                resetUserForm();
                loadUserList();
            } else {
                showMessage('更新用户失败: ' + response.message, 'error');
            }
        },
        error: function(xhr, status, error) {
            setFormLoading(false);
            console.error('更新用户失败:', error);
            showMessage('更新用户失败，请检查网络连接', 'error');
        }
    });
}

/**
 * 编辑用户
 */
function editUser(userId) {
    $.ajax({
        url: '/api/user/' + userId,
        method: 'GET',
        dataType: 'json',
        success: function(response) {
            if (response.success) {
                const user = response.data;
                $('#userId').val(user.id);
                $('#userName').val(user.name);
                $('#userEmail').val(user.email);
                $('#userAge').val(user.age);
                
                $('#submitText').text('更新用户');
                $('#cancelBtn').removeClass('hidden');
                
                showMessage('进入编辑模式', 'info');
            } else {
                showMessage('获取用户信息失败: ' + response.message, 'error');
            }
        },
        error: function(xhr, status, error) {
            console.error('获取用户信息失败:', error);
            showMessage('获取用户信息失败，请检查网络连接', 'error');
        }
    });
}

/**
 * 删除用户
 */
function deleteUser(userId) {
    if (!confirm('确定要删除这个用户吗？')) {
        return;
    }
    
    $.ajax({
        url: '/api/user/' + userId,
        method: 'DELETE',
        dataType: 'json',
        success: function(response) {
            if (response.success) {
                showMessage('用户删除成功', 'success');
                loadUserList();
            } else {
                showMessage('删除用户失败: ' + response.message, 'error');
            }
        },
        error: function(xhr, status, error) {
            console.error('删除用户失败:', error);
            showMessage('删除用户失败，请检查网络连接', 'error');
        }
    });
}

/**
 * 取消编辑
 */
function cancelEdit() {
    resetUserForm();
    showMessage('已取消编辑', 'info');
}

/**
 * 重置用户表单
 */
function resetUserForm() {
    $('#userForm')[0].reset();
    $('#userId').val('');
    $('#submitText').text('添加用户');
    $('#cancelBtn').addClass('hidden');
}

/**
 * 显示消息
 */
function showMessage(message, type) {
    const alertClass = type === 'success' ? 'alert-success' : 
                      type === 'error' ? 'alert-error' : 'alert-info';
    
    const messageHtml = `
        <div class="alert ${alertClass}">
            ${message}
        </div>
    `;
    
    $('#messageArea').html(messageHtml);
    
    // 3秒后自动隐藏消息
    setTimeout(function() {
        $('#messageArea').fadeOut(function() {
            $(this).empty().show();
        });
    }, 3000);
}

/**
 * 显示加载状态
 */
function showLoading() {
    $('#loadingIndicator').removeClass('hidden');
    $('#userTable').addClass('hidden');
    $('#noDataIndicator').addClass('hidden');
}

/**
 * 隐藏加载状态
 */
function hideLoading() {
    $('#loadingIndicator').addClass('hidden');
}

/**
 * 显示无数据状态
 */
function showNoData() {
    $('#userTable').addClass('hidden');
    $('#noDataIndicator').removeClass('hidden');
}

/**
 * 设置表单加载状态
 */
function setFormLoading(loading) {
    if (loading) {
        $('#submitBtn').prop('disabled', true);
        $('#submitText').addClass('hidden');
        $('#submitLoading').removeClass('hidden');
    } else {
        $('#submitBtn').prop('disabled', false);
        $('#submitText').removeClass('hidden');
        $('#submitLoading').addClass('hidden');
    }
}

// =================
// API测试功能
// =================

/**
 * 测试获取所有用户
 */
function testGetAllUsers() {
    $.ajax({
        url: '/api/user/',
        method: 'GET',
        dataType: 'json',
        success: function(response) {
            displayApiResult('GET /api/user/', response);
        },
        error: function(xhr, status, error) {
            displayApiError('GET /api/user/', xhr, error);
        }
    });
}

/**
 * 测试获取单个用户
 */
function testGetOneUser() {
    const userId = prompt('请输入要查询的用户ID:', '1');
    if (!userId) return;
    
    $.ajax({
        url: '/api/user/' + userId,
        method: 'GET',
        dataType: 'json',
        success: function(response) {
            displayApiResult('GET /api/user/' + userId, response);
        },
        error: function(xhr, status, error) {
            displayApiError('GET /api/user/' + userId, xhr, error);
        }
    });
}

/**
 * 测试创建用户
 */
function testCreateUser() {
    const testUser = {
        name: '测试用户' + Date.now(),
        email: 'test' + Date.now() + '@example.com',
        age: 25
    };
    
    $.ajax({
        url: '/api/user/',
        method: 'POST',
        contentType: 'application/json',
        data: JSON.stringify(testUser),
        dataType: 'json',
        success: function(response) {
            displayApiResult('POST /api/user/', response);
            if (response.success) {
                loadUserList(); // 刷新列表
            }
        },
        error: function(xhr, status, error) {
            displayApiError('POST /api/user/', xhr, error);
        }
    });
}

/**
 * 测试更新用户
 */
function testUpdateUser() {
    const userId = prompt('请输入要更新的用户ID:', '1');
    if (!userId) return;
    
    const updateData = {
        name: '更新后的用户名',
        email: 'updated@example.com',
        age: 30
    };
    
    $.ajax({
        url: '/api/user/' + userId,
        method: 'PUT',
        contentType: 'application/json',
        data: JSON.stringify(updateData),
        dataType: 'json',
        success: function(response) {
            displayApiResult('PUT /api/user/' + userId, response);
            if (response.success) {
                loadUserList(); // 刷新列表
            }
        },
        error: function(xhr, status, error) {
            displayApiError('PUT /api/user/' + userId, xhr, error);
        }
    });
}

/**
 * 测试删除用户
 */
function testDeleteUser() {
    const userId = prompt('请输入要删除的用户ID:');
    if (!userId) return;
    
    if (!confirm('确定要删除用户ID为 ' + userId + ' 的用户吗？')) return;
    
    $.ajax({
        url: '/api/user/' + userId,
        method: 'DELETE',
        dataType: 'json',
        success: function(response) {
            displayApiResult('DELETE /api/user/' + userId, response);
            if (response.success) {
                loadUserList(); // 刷新列表
            }
        },
        error: function(xhr, status, error) {
            displayApiError('DELETE /api/user/' + userId, xhr, error);
        }
    });
}

/**
 * 显示API测试结果
 */
function displayApiResult(apiCall, response) {
    const result = {
        api: apiCall,
        timestamp: new Date().toLocaleString(),
        status: 'SUCCESS',
        response: response
    };
    
    $('#apiResultContent').text(JSON.stringify(result, null, 2));
}

/**
 * 显示API测试错误
 */
function displayApiError(apiCall, xhr, error) {
    const result = {
        api: apiCall,
        timestamp: new Date().toLocaleString(),
        status: 'ERROR',
        error: error,
        statusCode: xhr.status,
        responseText: xhr.responseText
    };
    
    $('#apiResultContent').text(JSON.stringify(result, null, 2));
}
