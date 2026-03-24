import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import axios from 'axios'
import { useAuthStore } from './auth'
import { adminApi } from '../api/admin'

// 景点/学校数据类型
export interface Rating {
    userId: string;
    score: number;
}

export interface Attraction {
    id: number
    name: string
    category: string
    description: string
    location: string
    tags: string[]
    images: string[]
    popularity: number
    rating: number
    ratingData: Rating[]
    ratingCount?: number // 评价人数
    imageUrl?: string // 与旧模型兼容
    type?: 'scenic' | 'school' // 与旧模型兼容
    price?: number // 价格，可选
    facilities?: string[] // 设施列表，可选
    openTime?: string // 开放时间，可选
}

export const useAttractionsStore = defineStore('attractions', () => {
    const attractions = ref<Attraction[]>([])
    const loading = ref(true)
    const error = ref<string | null>(null)
    const searchKeyword = ref('')
    const sortBy = ref<'popularity' | 'rating' | 'name'>('popularity')
    const sortOrder = ref<'asc' | 'desc'>('desc')
    const popularityData = ref<Record<number, number>>({})
    const ratingData = ref<Record<number, Rating[]>>({})
    const dataPopulated = ref(false)

    // 终极数据净化和校验函数
    const sanitizeAttractions = (items: any[]): Attraction[] => {
        if (!Array.isArray(items)) return [];
        return items.map((item: any) => {
            // 1. 深度净化 ratingData
            const sanitizedRatingData = Array.isArray(item.ratingData)
                ? item.ratingData.reduce((acc: Rating[], r: any) => {
                    // 核心净化逻辑：确保评分记录是带有有效userId和正数分数的对象
                    if (r && r.userId && typeof r.score === 'number' && isFinite(r.score) && r.score > 0) {
                        acc.push({ userId: String(r.userId), score: r.score });
                    }
                    return acc;
                }, [])
                : [];

            // 2. 优先使用后端提供的评分，如果没有则基于 ratingData 重新计算
            let finalRating: number;
            if (typeof item.rating === 'number' && item.rating > 0) {
                // 如果后端提供了评分，直接使用
                finalRating = parseFloat(item.rating.toFixed(1));
            } else {
                // 如果后端没有评分，基于净化后的 ratingData 重新计算
                const totalScore = sanitizedRatingData.reduce((sum, r) => sum + r.score, 0);
                const ratingCount = sanitizedRatingData.length;
                finalRating = ratingCount > 0 ? parseFloat((totalScore / ratingCount).toFixed(1)) : 0;
            }

            // 3. 返回完全净化和标准化的对象
            return {
                ...item,
                id: item.id,
                name: item.name || '未知名称',
                popularity: typeof item.popularity === 'number' ? item.popularity : 0,
                rating: finalRating, // 使用优化后的评分逻辑
                ratingData: sanitizedRatingData,
                ratingCount: item.ratingCount || sanitizedRatingData.length, // 使用后端提供的ratingCount或ratingData长度
                type: item.category === '学校' ? 'school' : 'scenic',
                imageUrl: item.imageUrl || (item.images && item.images.length > 0 ? item.images[0] : `/api/images/${item.id}.webp`),
            };
        });
    };

    // 将数据持久化到 localStorage
    const persistAttractions = () => {
        try {
            localStorage.setItem('persistedAttractions_v7', JSON.stringify(attractions.value));
        } catch (e) {
            console.error('Failed to save attractions to localStorage', e);
        }
    };

    const loadPersistedAttractions = () => {
        const saved = localStorage.getItem('persistedAttractions_v7');
        if (saved) {
            try {
                const parsedData = JSON.parse(saved);
                attractions.value = sanitizeAttractions(parsedData);
                return true;
            } catch (e) {
                console.error('Failed to parse attractions from localStorage', e);
                return false;
            }
        }
        return false;
    };

    // 清理历史模拟数据
    const clearLegacyData = () => {
        // 清理所有历史版本的种子数据标记和缓存
        localStorage.removeItem('dataHasBeenSeeded_v4');
        localStorage.removeItem('dataHasBeenSeeded_v5');
        localStorage.removeItem('dataHasBeenSeeded_v6');
        localStorage.removeItem('dataHasBeenSeeded_v7');
        localStorage.removeItem('persistedAttractions_v3');
        localStorage.removeItem('persistedAttractions_v4');
        localStorage.removeItem('persistedAttractions_v5');
        localStorage.removeItem('persistedAttractions_v6');
        localStorage.removeItem('persistedAttractions_v7');
        console.log("已清理历史模拟数据缓存");
    };

    // 从后端获取数据
    const fetchAttractions = async () => {
        loading.value = true;
        error.value = null;

        try {
            // 清理历史模拟数据
            clearLegacyData();

            // 从后端获取真实数据
            const response = await axios.get('/api/attractions');
            // 确保我们从后端返回的包装对象中提取正确的景点数组
            const attractionsArray = response.data && response.data.data && response.data.data.attractions
                ? response.data.data.attractions
                : [];

            const sanitizedData = sanitizeAttractions(attractionsArray);
            if (sanitizedData.length > 0) {
                attractions.value = sanitizedData;
                console.log("从后端成功获取景点数据", sanitizedData.length);
            } else {
                throw new Error("后端返回的景点数据为空，请确保已执行数据初始化");
            }
        } catch (err: any) {
            console.error(`获取景点数据失败: ${err.message}`);
            error.value = `获取景点数据失败: ${err.message}。请确保后端服务正常运行且已执行数据初始化。`;
        } finally {
            loading.value = false;
        }
    };

    // 初始化演示数据
    const initializeDemoData = async () => {
        try {
            loading.value = true;
            console.log('开始初始化演示数据...');

            // 清理历史模拟数据
            clearLegacyData();

            // 调用后端初始化接口
            const result = await adminApi.initializeDemoData();

            if (result.success) {
                console.log('初始化成功:', result.message);
                console.log(`创建了 ${result.users} 个用户，${result.attractions} 个景点`);

                // 重新获取数据
                await fetchAttractions();

                return { success: true, message: result.message };
            } else {
                throw new Error(result.message || '初始化失败');
            }
        } catch (error: any) {
            console.error('初始化演示数据失败:', error);
            error.value = error.message;
            return { success: false, message: error.message };
        } finally {
            loading.value = false;
        }
    };

    // 检查是否需要初始化数据
    const checkAndInitializeIfNeeded = async () => {
        try {
            const status = await adminApi.checkBackendStatus();

            if (status.status === 'ok' && !status.hasData) {
                console.log('检测到后端无数据，开始自动初始化...');
                return await initializeDemoData();
            } else if (status.status === 'error') {
                console.error('后端服务异常:', status.message);
                error.value = `后端服务异常: ${status.message}`;
                return { success: false, message: status.message };
            }

            return { success: true, message: '数据已存在' };
        } catch (error: any) {
            console.error('检查数据状态失败:', error);
            return { success: false, message: error.message };
        }
    };

    // ========== 核心算法：Top-K 排序实现 ==========
    // 使用快速选择算法(QuickSelect)实现高效的Top-K排序
    // 算法思想：基于快速排序的分区思想，只对需要的部分进行排序
    // 时间复杂度：期望 O(n + k*log(k))，最坏情况 O(n²)
    // 空间复杂度：O(log(n)) 递归栈空间
    const partialQuickSort = (arr: Attraction[], k: number, compareFunc: (a: Attraction, b: Attraction) => number): Attraction[] => {
        // 边界条件检查
        if (!arr || arr.length === 0) return []
        if (k <= 0) return []
        if (arr.length <= k) {
            // 如果数组长度小于等于k，直接对整个数组排序
            return quickSortComplete([...arr], compareFunc)
        }

        // 创建数组副本，避免修改原数组
        const workArray = [...arr]

        // 使用快速选择算法找到第k小的元素的位置
        quickSelect(workArray, 0, workArray.length - 1, k - 1, compareFunc)

        // 对前k个元素进行完全排序（这k个元素已经是最小/最大的k个）
        const topKElements = workArray.slice(0, k)
        return quickSortComplete(topKElements, compareFunc)
    }

    // ========== 快速选择算法 (QuickSelect) ==========
    // 在数组中找到第k小的元素，并将其放在正确位置
    // 核心思想：利用分区操作，每次确定一个元素的最终位置
    const quickSelect = (
        arr: Attraction[],
        left: number,
        right: number,
        k: number,
        compareFunc: (a: Attraction, b: Attraction) => number
    ): void => {
        // 递归终止条件：只有一个元素时
        if (left >= right) return

        // 选择分区基准点（使用三数取中法优化性能）
        const pivotIndex = choosePivot(arr, left, right, compareFunc)

        // 执行分区操作，返回基准元素的最终位置
        const partitionIndex = partition(arr, left, right, pivotIndex, compareFunc)

        // 根据分区结果决定下一步搜索方向
        if (partitionIndex === k) {
            // 找到了第k小的元素，位置正确
            return
        } else if (partitionIndex > k) {
            // 第k小的元素在左半部分，递归搜索左半部分
            quickSelect(arr, left, partitionIndex - 1, k, compareFunc)
        } else {
            // 第k小的元素在右半部分，递归搜索右半部分
            quickSelect(arr, partitionIndex + 1, right, k, compareFunc)
        }
    }

    // ========== 三数取中法选择基准 ==========
    // 优化策略：在left、right、middle三个位置中选择中位数作为基准
    // 目的：避免最坏情况，提高算法平均性能
    const choosePivot = (
        arr: Attraction[],
        left: number,
        right: number,
        compareFunc: (a: Attraction, b: Attraction) => number
    ): number => {
        // 计算中间位置
        const middle = left + Math.floor((right - left) / 2)

        // 比较三个位置的元素大小关系
        const leftValue = arr[left]
        const middleValue = arr[middle]
        const rightValue = arr[right]

        // 找出三个元素的中位数索引
        if (compareFunc(leftValue, middleValue) <= 0) {
            if (compareFunc(middleValue, rightValue) <= 0) {
                return middle  // left <= middle <= right
            } else if (compareFunc(leftValue, rightValue) <= 0) {
                return right   // left <= right < middle
            } else {
                return left    // right < left <= middle
            }
        } else {
            if (compareFunc(leftValue, rightValue) <= 0) {
                return left    // middle < left <= right
            } else if (compareFunc(middleValue, rightValue) <= 0) {
                return right   // middle <= right < left
            } else {
                return middle  // right < middle < left
            }
        }
    }

    // ========== 分区操作 (Partition) ==========
    // 将数组分为两部分：小于基准的元素在左边，大于基准的元素在右边
    // 返回基准元素的最终位置
    const partition = (
        arr: Attraction[],
        left: number,
        right: number,
        pivotIndex: number,
        compareFunc: (a: Attraction, b: Attraction) => number
    ): number => {
        // 将基准元素移动到末尾
        swap(arr, pivotIndex, right)
        const pivotValue = arr[right]

        // 双指针分区法
        let storeIndex = left  // 存储下一个小于基准元素的位置

        // 遍历数组，将小于基准的元素移到左边
        for (let i = left; i < right; i++) {
            // 如果当前元素小于等于基准元素
            if (compareFunc(arr[i], pivotValue) <= 0) {
                // 将当前元素移到"小于基准"区域
                swap(arr, i, storeIndex)
                storeIndex++
            }
        }

        // 将基准元素放到正确位置（分界点）
        swap(arr, storeIndex, right)

        // 返回基准元素的最终位置
        return storeIndex
    }

    // ========== 元素交换辅助函数 ==========
    const swap = (arr: Attraction[], i: number, j: number): void => {
        if (i !== j) {
            const temp = arr[i]
            arr[i] = arr[j]
            arr[j] = temp
        }
    }

    // ========== 完全快速排序 ==========
    // 对小规模数组进行完全排序（用于Top-K的最后阶段）
    const quickSortComplete = (arr: Attraction[], compareFunc: (a: Attraction, b: Attraction) => number): Attraction[] => {
        if (arr.length <= 1) return arr

        // 递归终止条件：数组长度小于等于阈值时使用插入排序
        if (arr.length <= 10) {
            return insertionSort(arr, compareFunc)
        }

        // 选择基准并分区
        const pivotIndex = choosePivot(arr, 0, arr.length - 1, compareFunc)
        const pivot = arr[pivotIndex]

        // 三路分区：小于、等于、大于基准的元素
        const less: Attraction[] = []
        const equal: Attraction[] = []
        const greater: Attraction[] = []

        for (const item of arr) {
            const cmp = compareFunc(item, pivot)
            if (cmp < 0) {
                less.push(item)
            } else if (cmp > 0) {
                greater.push(item)
            } else {
                equal.push(item)
            }
        }

        // 递归排序并合并结果
        return [
            ...quickSortComplete(less, compareFunc),
            ...equal,
            ...quickSortComplete(greater, compareFunc)
        ]
    }

    // ========== 插入排序 ==========
    // 对小规模数组使用插入排序（性能优于快速排序）
    const insertionSort = (arr: Attraction[], compareFunc: (a: Attraction, b: Attraction) => number): Attraction[] => {
        const result = [...arr]

        // 从第二个元素开始，逐个插入到已排序部分的正确位置
        for (let i = 1; i < result.length; i++) {
            const current = result[i]
            let j = i - 1

            // 向左移动，找到插入位置
            while (j >= 0 && compareFunc(result[j], current) > 0) {
                result[j + 1] = result[j]
                j--
            }

            // 插入到正确位置
            result[j + 1] = current
        }

        return result
    }

    // 搜索功能
    const searchAttractions = (keyword: string) => {
        let filtered = attractions.value

        // 根据关键词搜索
        if (keyword) {
            const lowerKeyword = keyword.toLowerCase()
            filtered = filtered.filter(attraction =>
                attraction.name.toLowerCase().includes(lowerKeyword) ||
                (attraction.description && attraction.description.toLowerCase().includes(lowerKeyword)) ||
                attraction.location.toLowerCase().includes(lowerKeyword) ||
                (attraction.tags && attraction.tags.some(tag => tag.toLowerCase().includes(lowerKeyword)))
            )
        }

        return filtered
    }

    // 获取推荐结果（Top 10）
    const getRecommendations = computed(() => {
        let filtered = searchAttractions(searchKeyword.value)

        // 定义比较函数
        const compareFunc = (a: Attraction, b: Attraction) => {
            let comparison = 0

            switch (sortBy.value) {
                case 'popularity':
                    comparison = b.popularity - a.popularity
                    break
                case 'rating':
                    comparison = b.rating - a.rating
                    break
                case 'name':
                    comparison = a.name.localeCompare(b.name)
                    break
            }

            return sortOrder.value === 'desc' ? comparison : -comparison
        }

        // 使用部分排序算法获取前10个结果
        return partialQuickSort(filtered, 10, compareFunc)
    })

    // 获取热门推荐
    const popularAttractions = computed(() => {
        return partialQuickSort(attractions.value, 10, (a, b) => b.popularity - a.popularity)
    })

    // 获取高评分推荐
    const topRatedAttractions = computed(() => {
        return partialQuickSort(attractions.value, 10, (a, b) => b.rating - a.rating)
    })

    // 根据类型获取推荐
    const getAttractionsByType = (type: 'scenic' | 'school', limit: number = 10) => {
        const filtered = attractions.value.filter(a => a.type === type)
        return partialQuickSort(filtered, limit, (a, b) => b.popularity - a.popularity)
    }

    // 设置搜索条件
    const setSearchKeyword = (keyword: string) => {
        searchKeyword.value = keyword
    }

    const setSortBy = (sort: 'popularity' | 'rating' | 'name') => {
        sortBy.value = sort
    }

    const setSortOrder = (order: 'asc' | 'desc') => {
        sortOrder.value = order
    }

    // 获取景点详情
    const getAttractionById = (id: number) => {
        return attractions.value.find(a => a.id === id)
    }

    // 增加浏览量
    const incrementPopularity = async (attractionId: number) => {
        const attraction = attractions.value.find(a => a.id === attractionId);
        if (attraction) {
            try {
                // 先更新前端显示
                attraction.popularity += 1;

                // 发送请求到后端API
                const response = await axios.post(`/api/attractions/${attractionId}/popularity`);

                if (response.data.success) {
                    // 使用后端返回的实际值更新
                    attraction.popularity = response.data.data.popularity;
                    console.log(`景点 ${attractionId} 热度更新成功，新热度: ${attraction.popularity}`);
                } else {
                    console.error('更新景点热度失败:', response.data.message);
                }

                // 更新本地缓存
                persistAttractions();
            } catch (error) {
                console.error('更新景点热度出错:', error);
                // 出错时仍然保存本地状态，避免丢失
                persistAttractions();
            }
        }
    }

    // 新增或修改评分
    const addRating = async (attractionId: number, userId: string, newScore: number) => {
        try {
            // 获取认证令牌
            const token = localStorage.getItem('authToken');

            if (!token) {
                console.error('评分失败：未找到认证令牌');
                return false;
            }

            // 打印调试信息
            console.log('提交评分信息:', {
                attractionId,
                userId,
                score: newScore,
                hasToken: !!token
            });

            // 发送评分到后端
            const response = await axios.post(`/api/attractions/${attractionId}/rating`,
                {
                    score: newScore
                },
                {
                    headers: {
                        'Content-Type': 'application/json',
                        'Authorization': `Bearer ${token}`
                    }
                }
            );

            console.log('评分响应:', response.data);

            if (response.data.success) {
                // 立即获取最新的完整评分信息（包括评价人数）
                try {
                    const ratingResponse = await axios.get(`/api/attractions/${attractionId}/rating`);
                    if (ratingResponse.data.success) {
                        // 更新前端数据，完全使用后端返回的准确数据
                        const attraction = attractions.value.find(a => a.id === attractionId);
                        if (attraction) {
                            // 使用后端返回的平均评分和评价人数
                            attraction.rating = parseFloat((ratingResponse.data.data.averageRating || 0).toFixed(1));
                            attraction.ratingCount = ratingResponse.data.data.totalRatings || 0;

                            // 完全重建ratingData数组，使用后端的完整数据
                            const ratingsList = ratingResponse.data.data.ratings || [];
                            attraction.ratingData = ratingsList.map((rating: any) => ({
                                userId: rating.userId.toString(),
                                score: rating.score
                            }));

                            console.log(`景点 ${attractionId} 数据已更新 (完全基于后端数据):`, {
                                评分: attraction.rating,
                                评价人数: attraction.ratingCount,
                                实际评分数据数量: attraction.ratingData.length,
                                用户当前评分: newScore
                            });

                            // 保存到本地存储
                            persistAttractions();
                        }
                    }
                } catch (error) {
                    console.error('获取景点最新评分信息失败，重新获取所有景点数据:', error);
                    // 如果获取评分详情失败，重新获取所有景点数据
                    await fetchAttractions();
                }

                console.log('评分提交成功，景点数据已更新');
                return true;
            } else {
                console.error('评分失败:', response.data.message);
                return false;
            }
        } catch (error: any) {
            console.error('评分请求错误:', error.response?.data || error.message || error);
            return false;
        }
    }

    // 初始化时获取数据
    if (attractions.value.length === 0) {
        fetchAttractions()
    }

    return {
        attractions,
        loading,
        error,
        searchKeyword,
        sortBy,
        sortOrder,
        fetchAttractions,
        getRecommendations,
        popularAttractions,
        topRatedAttractions,
        getAttractionsByType,
        setSearchKeyword,
        setSortBy,
        setSortOrder,
        getAttractionById,
        searchAttractions,
        incrementPopularity,
        addRating,
        // 数据初始化相关方法
        initializeDemoData,
        checkAndInitializeIfNeeded,
        clearLegacyData,
        // 导出算法测试函数（用于性能验证）
        testTopKAlgorithm: () => testTopKPerformance(attractions.value)
    }
})

// ========== 算法性能测试函数 ==========
// 用于验证Top-K算法的正确性和性能优势
// 在浏览器控制台中可调用: useAttractionsStore().testTopKAlgorithm()
const testTopKPerformance = (attractions: Attraction[]) => {
    console.log('🚀 开始Top-K算法性能测试...\n')

    const k = 10
    const testData = [...attractions]
    console.log(`📊 测试数据规模: ${testData.length} 个景点`)
    console.log(`🎯 目标: 获取热度前 ${k} 的景点\n`)

    // 定义比较函数（按热度降序）
    const compareFunc = (a: Attraction, b: Attraction) => b.popularity - a.popularity

    // 测试传统完全排序方法
    console.time('🐌 传统完全排序算法')
    const traditionalResult = [...testData].sort(compareFunc).slice(0, k)
    console.timeEnd('🐌 传统完全排序算法')

    // 测试我们的Top-K算法
    console.time('⚡ 优化Top-K算法')
    const workArray = [...testData]
    // 模拟partialQuickSort的逻辑
    quickSelect(workArray, 0, workArray.length - 1, k - 1, compareFunc)
    const topKElements = workArray.slice(0, k)
    const optimizedResult = quickSortComplete(topKElements, compareFunc)
    console.timeEnd('⚡ 优化Top-K算法')

    // 验证结果正确性
    const isCorrect = traditionalResult.every((item, index) =>
        item.id === optimizedResult[index].id
    )

    console.log('\n📋 测试结果:')
    console.log(`✅ 算法正确性: ${isCorrect ? '通过' : '失败'}`)
    console.log(`📈 理论时间复杂度对比:`)
    console.log(`   传统排序: O(n log n) = O(${testData.length} × log(${testData.length})) ≈ ${Math.round(testData.length * Math.log2(testData.length))} 单位`)
    console.log(`   Top-K算法: O(n + k log k) = O(${testData.length} + ${k} × log(${k})) ≈ ${Math.round(testData.length + k * Math.log2(k))} 单位`)
    console.log(`💰 理论性能提升: ${Math.round((testData.length * Math.log2(testData.length)) / (testData.length + k * Math.log2(k)) * 100) / 100}x\n`)

    // 显示Top-K结果
    console.log('🏆 热度前10景点:')
    optimizedResult.forEach((item, index) => {
        console.log(`${index + 1}. ${item.name} (热度: ${item.popularity})`)
    })

    return {
        correct: isCorrect,
        traditional: traditionalResult,
        optimized: optimizedResult,
        dataSize: testData.length,
        k: k
    }

    // 内部辅助函数（复制上面的实现）
    function quickSelect(arr: Attraction[], left: number, right: number, k: number, compareFunc: (a: Attraction, b: Attraction) => number): void {
        if (left >= right) return
        const pivotIndex = choosePivot(arr, left, right, compareFunc)
        const partitionIndex = partition(arr, left, right, pivotIndex, compareFunc)
        if (partitionIndex === k) return
        else if (partitionIndex > k) quickSelect(arr, left, partitionIndex - 1, k, compareFunc)
        else quickSelect(arr, partitionIndex + 1, right, k, compareFunc)
    }

    function choosePivot(arr: Attraction[], left: number, right: number, compareFunc: (a: Attraction, b: Attraction) => number): number {
        const middle = left + Math.floor((right - left) / 2)
        const leftValue = arr[left], middleValue = arr[middle], rightValue = arr[right]
        if (compareFunc(leftValue, middleValue) <= 0) {
            if (compareFunc(middleValue, rightValue) <= 0) return middle
            else if (compareFunc(leftValue, rightValue) <= 0) return right
            else return left
        } else {
            if (compareFunc(leftValue, rightValue) <= 0) return left
            else if (compareFunc(middleValue, rightValue) <= 0) return right
            else return middle
        }
    }

    function partition(arr: Attraction[], left: number, right: number, pivotIndex: number, compareFunc: (a: Attraction, b: Attraction) => number): number {
        swap(arr, pivotIndex, right)
        const pivotValue = arr[right]
        let storeIndex = left
        for (let i = left; i < right; i++) {
            if (compareFunc(arr[i], pivotValue) <= 0) {
                swap(arr, i, storeIndex)
                storeIndex++
            }
        }
        swap(arr, storeIndex, right)
        return storeIndex
    }

    function quickSortComplete(arr: Attraction[], compareFunc: (a: Attraction, b: Attraction) => number): Attraction[] {
        if (arr.length <= 1) return arr
        if (arr.length <= 10) return insertionSort(arr, compareFunc)
        const pivotIndex = choosePivot(arr, 0, arr.length - 1, compareFunc)
        const pivot = arr[pivotIndex]
        const less: Attraction[] = [], equal: Attraction[] = [], greater: Attraction[] = []
        for (const item of arr) {
            const cmp = compareFunc(item, pivot)
            if (cmp < 0) less.push(item)
            else if (cmp > 0) greater.push(item)
            else equal.push(item)
        }
        return [...quickSortComplete(less, compareFunc), ...equal, ...quickSortComplete(greater, compareFunc)]
    }

    function insertionSort(arr: Attraction[], compareFunc: (a: Attraction, b: Attraction) => number): Attraction[] {
        const result = [...arr]
        for (let i = 1; i < result.length; i++) {
            const current = result[i]
            let j = i - 1
            while (j >= 0 && compareFunc(result[j], current) > 0) {
                result[j + 1] = result[j]
                j--
            }
            result[j + 1] = current
        }
        return result
    }

    function swap(arr: Attraction[], i: number, j: number): void {
        if (i !== j) { const temp = arr[i]; arr[i] = arr[j]; arr[j] = temp }
    }
} 