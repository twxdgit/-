<template>
  <div class="container">
    <!-- 左侧地图组件 -->
    <div class="map-container">
      <component :is="selectedMapComponent" 
        ref="mapComponent"
        @nearbyMarkersChanged="handleNearbyMarkersChanged" 
        @routeDistance="handleRouteDistance"
        :filterType="filterType"
        :startMarker="startMarker"
        :endMarker="singleEndMarker"
        :endPlaces="multipleEndPlaces"
      />
    </div>

    <!-- 右侧功能组件 -->
    <div class="form-container">
      <div>
        <label for="startPlace">出发地点：</label>
        <input type="text" id="startPlace" v-model="startPlace">
      </div>
      <div>
        <label for="singleEndPlace">单目的地：</label>
        <input type="text" id="singleEndPlace" v-model="singleEndPlace" @input="parseSingleEndPlace">
      </div>
      <div>
        <label for="multipleEndPlaces">多目的地（多个地点用逗号分隔）：</label>
        <input type="text" id="multipleEndPlaces" v-model="multipleEndPlace" @input="parseMultipleEndPlaces">
      </div>
      <div>
        <label for="mapComponentSelector">选择景区或者学校</label>
        <select id="mapComponentSelector" v-model="selectedMapComponent">
          <option value="MapComponent">北京邮电大学</option>
          <option value="MapComponent1">北京大学</option>
          <option value="MapComponent2">清华大学</option>
          <option value="MapComponent_颐和园">颐和园</option>
          <option value="MapComponent_故宫博物院">故宫博物馆</option>
          <option value="MapComponent_北航">北京航空航天大学</option>
          <option value="MapComponent_北理">北京理工大学</option>
          <option value="MapComponent_北影">北京电影学院</option>
          <option value="MapComponent_北京动物园">北京动物园</option>
          <option value="MapComponent_长城">八达岭长城</option>
          <option>天安门广场</option>
          <option>中国人民大学</option>
          <option>首都医科大学</option>
          <option>北京师范大学</option>
          <option>中央财经大学</option>
          <option>天坛公园</option>
          <option>圆明园</option>
          <option>地坛公园</option>
          <option>中国政法大学</option>
        </select>
      </div>
      <div>
        <label for="filterType">筛选场所、建筑类型：</label>
        <select id="filterType" v-model="filterType">
          <option value="">全部</option>
          <option value="运动场所">运动场所</option>
          <option value="其他场所">其他场所</option>
          <option value="餐饮场所">餐饮场所</option>
          <option value="超市场所">超市场所</option>
          <option value="服务场所">服务场所</option>
          <option value="建筑">建筑</option>
          <option value="景点">景点</option>
          <option value="咖啡馆">咖啡馆</option>
          <option value="图书馆">图书馆</option>
        </select>
      </div>
      <button @click="startNavigation">开始导航</button>
      <div>
        <label for="navigationRoute">导航信息：</label>
        <textarea id="navigationRoute" v-model="navigationMessage" readonly rows="5"></textarea>
      </div>
      <!-- 显示附近标记点距离排序 -->
      <div>
        <h3>附近场所距离排序</h3>
        <ul>
          <li v-for="(marker, index) in nearbyMarkers" :key="index">
            {{ marker.name }} - {{ marker.distance.toFixed(2) }} 米
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script>
import MapComponent from '../components/MapComponent.vue';
import MapComponent1 from '../components/MapComponent1.vue';
import MapComponent2 from '../components/MapComponent2.vue';
import MapComponent_颐和园 from '../components/MapComponent_颐和园.vue';
import MapComponent_故宫博物院 from '../components/MapComponent_故宫博物院.vue';
import MapComponent_北航 from '../components/MapComponent_北航.vue';
import MapComponent_北理 from '../components/MapComponent_北理.vue';

export default {
  name: 'Place_Inquiry',
  components: {
    MapComponent,
    MapComponent1,
    MapComponent2,
    MapComponent_颐和园,
    MapComponent_故宫博物院,
    MapComponent_北航,
    MapComponent_北理,
  },
  data() {
    return {
      startPlace: '',        // 出发地输入框
      singleEndPlace: '',     // 单目的地输入框
      multipleEndPlace: '',   // 多目的地输入框
      singleEndMarker: null,  // 单目的地标记
      multipleEndPlaces: [],  // 拆分后的多目的地数组
      selectedMapComponent: 'MapComponent', // 当前地图组件
      navigationMessage: '',  // 导航信息显示
      nearbyMarkers: [],      // 附近标记点列表
      filterType: '',         // 筛选类型
      startMarker: null       // 实际传递给地图组件的起点
    };
  },
  methods: {
    /**
     * 解析单目的地输入框
     */
    parseSingleEndPlace() {
      this.singleEndMarker = this.singleEndPlace.trim() || null;
    },

    /**
     * 解析多目的地输入框（支持多个地点）
     */
    parseMultipleEndPlaces() {
      this.multipleEndPlaces = this.multipleEndPlace.split(',').map(place => place.trim()).filter(place => place);
    },

    /**
     * 开始导航处理
     */
    startNavigation() {
      // 校验输入
      if (!this.startPlace) {
        this.navigationMessage = '请输入出发地';
        return;
      }

      // 清空之前的导航信息
      this.navigationMessage = '';
      
      // 处理单目的地导航
      if (this.singleEndMarker) {
        this.startMarker = this.startPlace;
        
        // 检查地图组件是否已加载完成
        if (!this.$refs.mapComponent || !this.$refs.mapComponent.map) {
          console.error('地图组件未加载完成，请稍后再试');
          this.navigationMessage = '地图组件未加载完成，请稍后再试';
          return;
        }
        
        this.$refs.mapComponent.findRoute(this.startPlace, this.singleEndMarker);
        return;
      }
      
      // 处理多目的地导航
      if (this.multipleEndPlaces.length > 0) {
        this.startMarker = this.startPlace;
        
        // 检查地图组件是否已加载完成
        if (!this.$refs.mapComponent || !this.$refs.mapComponent.map) {
          console.error('地图组件未加载完成，请稍后再试');
          this.navigationMessage = '地图组件未加载完成，请稍后再试';
          return;
        }
        
        this.$refs.mapComponent.findRouteMultiple(this.startPlace, this.multipleEndPlaces);
        return;
      }
      
      // 无有效目的地
      this.navigationMessage = '请输入单目的地或多目的地';
    },

    /**
     * 处理附近标记点变化事件
     */
    handleNearbyMarkersChanged(markers) {
      this.nearbyMarkers = markers;
    },

    /**
     * 处理路线距离计算结果事件
     */
    handleRouteDistance(data) {
      this.navigationMessage = data.message;
    }
  }
}
</script>

<style scoped>
.container {
  display: flex;
  height: 100vh; /* 占满整个视口高度 */
}

.map-container {
  flex: 0 0 60%; /* 占左侧60%宽度 */
  height: 100%;
}

.form-container {
  flex: 0 0 40%; /* 占右侧40%宽度 */
  padding: 20px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 15px;
}

label {
  display: block;
  margin-bottom: 5px;
}

input, select, textarea {
  width: 100%;
  padding: 8px;
  box-sizing: border-box;
}

button {
  padding: 10px;
  background-color: #007BFF;
  color: white;
  border: none;
  cursor: pointer;
}

button:hover {
  background-color: #0056b3;
}
</style>