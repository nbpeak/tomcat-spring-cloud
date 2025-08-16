package com.example.service;

import com.example.model.User;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 用户服务类
 */
@Service
public class UserService {
    
    private static final Map<Long, User> userStorage = new HashMap<>();
    private static final AtomicLong idGenerator = new AtomicLong(1);
    
    // 初始化测试数据
    static {
        userStorage.put(1L, new User(1L, "张三", "zhangsan@example.com", 25));
        userStorage.put(2L, new User(2L, "李四", "lisi@example.com", 30));
        userStorage.put(3L, new User(3L, "王五", "wangwu@example.com", 28));
        idGenerator.set(4L); // 设置下一个ID
    }
    
    /**
     * 获取所有用户
     */
    public List<User> getAllUsers() {
        return new ArrayList<>(userStorage.values());
    }
    
    /**
     * 根据ID获取用户
     */
    public User getUserById(Long id) {
        return userStorage.get(id);
    }
    
    /**
     * 创建用户
     */
    public User createUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("用户信息不能为空");
        }
        
        // 验证必填字段
        if (user.getName() == null || user.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("邮箱不能为空");
        }
        if (user.getAge() <= 0) {
            throw new IllegalArgumentException("年龄必须大于0");
        }
        
        // 生成新ID
        Long newId = idGenerator.getAndIncrement();
        user.setId(newId);
        
        // 保存用户
        userStorage.put(newId, user);
        
        return user;
    }
    
    /**
     * 更新用户
     */
    public User updateUser(Long id, User user) {
        if (id == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        
        if (!userStorage.containsKey(id)) {
            throw new IllegalArgumentException("用户不存在");
        }
        
        if (user == null) {
            throw new IllegalArgumentException("用户信息不能为空");
        }
        
        // 验证必填字段
        if (user.getName() == null || user.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("邮箱不能为空");
        }
        if (user.getAge() <= 0) {
            throw new IllegalArgumentException("年龄必须大于0");
        }
        
        // 设置ID并更新
        user.setId(id);
        userStorage.put(id, user);
        
        return user;
    }
    
    /**
     * 删除用户
     */
    public boolean deleteUser(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        
        return userStorage.remove(id) != null;
    }
    
    /**
     * 检查用户是否存在
     */
    public boolean userExists(Long id) {
        return id != null && userStorage.containsKey(id);
    }
}
