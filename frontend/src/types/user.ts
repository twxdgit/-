/**
 * 用户基本信息
 */
export interface User {
    id: string;                    // 用户ID，唯一标识
    username: string;              // 用户名
    email: string;                 // 邮箱
    password?: string;             // 用户密码 (仅用于注册和模拟数据，不应持久化到前端状态)
    avatarUrl?: string;             // 头像图片的URL (可选)
    registrationDate: Date;        // 注册时间
}

/**
 * 用户偏好信息
 */
export interface UserPreferences {
    userId: string;                  // 关联的用户ID
    favoriteAttractionTypes: string[]; // 喜欢的景点类型 (例如：['历史文化', '自然风光', '学校'])
    // 可以根据需要添加更多偏好设置，例如：
    // preferredCuisines: string[]; // 喜欢的菜系
    // notificationSettings: { ... }; // 通知设置
}

/**
 * 用户行为数据 - 景点评价
 */
export interface UserReview {
    attractionId: string; // 景点ID
    rating: number;       // 评分 (例如 1-5)
    comment?: string;      // 评论内容 (可选)
    reviewDate: Date;     // 评价日期
}

/**
 * 用户行为数据 - 浏览历史条目
 */
export interface BrowsingHistoryEntry {
    itemId: string;       // 浏览的项目ID (可以是景点ID, 日记ID等)
    itemType: 'attraction' | 'diary' | 'school'; // 项目类型
    timestamp: Date;      // 浏览时间
}

/**
 * 用户行为数据 - 搜索记录条目
 */
export interface SearchHistoryEntry {
    query: string;        // 搜索查询词
    timestamp: Date;      // 搜索时间
    // searchLocation?: string; // 如果搜索与特定位置相关 (可选)
}

/**
 * 用户行为数据
 */
export interface UserBehaviorData {
    userId: string;                          // 关联的用户ID
    browsingHistory: BrowsingHistoryEntry[]; // 浏览历史
    searchHistory: SearchHistoryEntry[];     // 搜索记录
    favoriteAttractions: string[];           // 收藏的景点ID列表
    reviews: UserReview[];                   // 写过的评价
    // 可以根据需要添加更多行为数据，例如：
    // travelDiaries: string[]; // 发表的旅游日记ID列表
    // upvotedDiaries: string[]; // 点赞的日记ID列表
}

// 示例：创建一个完整的用户档案，结合以上接口
export interface UserProfile extends User {
    preferences: UserPreferences;
    behaviorData: UserBehaviorData;
}

/**
 * 登录凭据
 */
export interface LoginCredentials {
    email: string;
    password: string;
}

/**
 * 注册信息
 */
export interface RegistrationInfo {
    username: string;
    email: string;
    password: string;
    avatarUrl?: string;
} 