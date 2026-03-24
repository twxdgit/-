export * from './user';

// 在这里定义你的新类型

export interface Attraction {
    // 在这里定义景点类型
}

export interface Recommendation {
    // 在这里定义推荐类型
}
export interface Spot {
    id: number;
    name: string;
    type: 'spot' | 'school';
    category: string;
    description: string;
    location: Location;
    popularity: number;
    rating: number;
    images: string[];
}

// 位置类型
export interface Location {
    latitude: number;
    longitude: number;
    address: string;
}

// 设施类型
export interface Facility {
    id: number;
    name: string;
    type: string;
    location: Location;
    description: string;
    openHours: string;
}

// 路线类型
export interface Route {
    id: number;
    name: string;
    spots: Spot[];
    distance: number;
    duration: number;
    description: string;
}

// 评论类型
export interface Comment {
    id: number;// 评论ID
    content: string;// 评论内容
    author: Author;// 评论作者
    createdAt: string;// 评论创建时间
}

// 旅游日记类型
export interface TravelDiary {
    id: number;// ID
    title: string;// 标题
    content: string;//  内容
    images: string[];// 图片
    videos: string[];// 视频
    author: Author;// 作者
    createdAt: string;// 创建时间
    views: number;// 浏览量
    rating: number;//  评分
    location: string;//  位置
    tags: string[];// 标签
    comments?: Comment[];// 评论列表
}

// 用户类型 - 这部分与 user.ts 冲突，将被删除
/*
export interface User {
    id: number;
    username: string;
    avatar: string;
    preferences: string[];
}
*/

export interface Author {
    id: number;
    username: string;
    avatar: string;
}

export interface DiaryResponse {
    success?: boolean;
    message?: string;
    data?: {
        diaries: TravelDiary[];
    };
    // 直接包含diaries数组的格式
    diaries?: TravelDiary[];
}