<template>
  <div id="wrap" class="my-map">
    <div id="mapContainer"></div>
    <!-- 调试信息显示区域 -->
    <div id="debugInfo" style="position: fixed; bottom: 10px; left: 10px; background-color: rgba(0,0,0,0.7); color: white; padding: 10px; z-index: 1000;"></div>
  </div>
</template>

<script>

export default {
  name: 'MapComponent',

  props: {
    filterType: {
      type: String,
      default: ''
    },
    startMarker: {
      type: String,
      default: null
    },
    endMarker: {
      type: String,
      default: null
    },
    endPlaces: Array  // 新增多目的地属性
  },
  data() {
    return {
      allMarkers: [],
      allPolylines: [],
      map: null,
      graph: null,
      infoWindow: null,
      markersLoaded: false  // 新增标记点加载状态
    }
  },
  mounted() {
    this.loadMap();
  },
  watch: {
    filterType(newValue) {
      this.updateMarkersVisibility(newValue);
    },
    startMarker(newValue) {
      // 确保地图已加载完成
      if (!this.map) {
        console.error('地图组件未加载完成，无法执行导航');
        return;
      }
      
      if (newValue && this.endMarker) {
        this.findRoute(newValue, this.endMarker);
      }else if (newValue && this.endPlaces && this.endPlaces.length > 0) {
        this.findRouteMultiple(newValue, this.endPlaces);
      }
    },
    endMarker(newValue) {
      // 确保地图已加载完成
      if (!this.map) {
        console.error('地图组件未加载完成，无法执行导航');
        return;
      }
      
      if (newValue && this.startMarker) {
        this.findRoute(this.startMarker, newValue);
      }
    },
    endPlaces(newValue) {
      // 确保地图已加载完成
      if (!this.map) {
        console.error('地图组件未加载完成，无法执行导航');
        return;
      }
      
      if (newValue && newValue.length > 0 && this.startMarker) {
        this.findRouteMultiple(this.startMarker, newValue);
      }
    }
  },
  methods: {
    loadMap() {
      const showDebugInfo = (message) => {
        const debugDiv = document.getElementById('debugInfo');
        if (debugDiv) {
          debugDiv.innerHTML += `<p>${message}</p>`;
        }
        console.log(message);
      };

      let allMarkers = [];
      let allPolylines = [];
      let markersLoaded = false;
      let map = null;
      let infoWindow = null;
      
      // 存储所有路径点（点到点形式）
      const pathSegments = [
        [
          {"lng": 116.360113, "lat": 39.960597},  //<!-- 足球场 -->
          {"lng": 116.359379, "lat": 39.960564}, //节点1
          {"lng": 116.359331, "lat": 39.96165},  //节点2
          {"lng": 116.359229, "lat": 39.96165},  //节点3
          {"lng": 116.359239, "lat": 39.961983},  //节点4
    ],
        [
          {"lng": 116.360706, "lat": 39.961904},  //<!-- 游泳馆 -->
          {"lng": 116.360709, "lat": 39.962386},  //节点1
          {"lng": 116.358757, "lat": 39.962312},  //节点2
          {"lng": 116.358725, "lat": 39.962669},  //节点3
          {"lng": 116.359033, "lat": 39.962697},  //<!-- 篮球场 -->
          {"lng": 116.360014, "lat": 39.962689},   //<!-- 网球场 -->
          {"lng": 116.358694, "lat": 39.963313},  //节点4n
          {"lng": 116.359281, "lat": 39.963312},  //<!-- 学生食堂 -->
          {"lng": 116.3587, "lat": 39.963601},  //节点5
          {"lng": 116.358477, "lat": 39.963583},  // <!-- 矮子食堂 -->
          {"lng": 116.3587, "lat": 39.963601},  //节点5
          {"lng": 116.358662, "lat": 39.963848},  //节点6
          {"lng": 116.358174, "lat": 39.963844},  //节点7
          {"lng": 116.35809, "lat": 39.96371},    //<!-- 物美超市 -->
          {"lng": 116.357149, "lat": 39.963803},  //节点8
          {"lng": 116.357139, "lat": 39.963983},  //节点9
          {"lng": 116.356706, "lat": 39.963937},  //<!-- 矮子食堂？？ -->
          {"lng": 116.357175, "lat": 39.963553},  //节点10
          {"lng": 116.356692, "lat": 39.963577},  //学8公寓
          {"lng": 116.356258, "lat": 39.963655},  //节点12
          {"lng": 116.356252, "lat": 39.963758},  //节点11
          {"lng": 116.355875, "lat": 39.963591},  //<!-- 学5公寓 -->
          {"lng": 116.357211, "lat": 39.962904},  //节点13
          {"lng": 116.357248, "lat": 39.962246},  //节点14
          {"lng": 116.357253, "lat": 39.961991},  //节点14.5
          {"lng": 116.35728, "lat": 39.961736},  //节点15
          {"lng": 116.357318, "lat": 39.960437},  //节点16
          {"lng": 116.356249, "lat": 39.960452},  //<!-- 教3楼 -->
          {"lng": 116.356262, "lat": 39.962916},  //节点21
          {"lng": 116.356268, "lat": 39.962472},  //节点22
          {"lng": 116.356295, "lat": 39.96223},  //节点23
          {"lng": 116.355495, "lat": 39.962217},  //节点24
          {"lng": 116.35549, "lat": 39.961933},  //节点25
          {"lng": 116.355538, "lat": 39.961128},  //节点26
          {"lng": 116.356356, "lat": 39.961928},  //<!-- 教4楼 -->
          {"lng": 116.357253, "lat": 39.961991},  //节点14.5
          {"lng": 116.357981, "lat": 39.961932},  //<!-- 教1楼 -->
          {"lng": 116.358745, "lat": 39.961966},  //节点教1-体育馆
          {"lng": 116.359239, "lat": 39.961983},  //节点4
          {"lng": 116.357801, "lat": 39.962793},  //<!-- 图书馆 -->
          {"lng": 116.357211, "lat": 39.962904},  //节点13
          {"lng": 116.356737, "lat": 39.962932},  //<!-- 学4公寓 -->
          {"lng": 116.355873, "lat": 39.962849},  //<!-- 学3公寓 -->
    {"lng": 116.355495, "lat": 39.962217},  //节点24
    {"lng": 116.355443, "lat": 39.962865},  //学3-西门节点
    {"lng": 116.355422, "lat": 39.963482},  //学5-西门节点
    {"lng": 116.355417, "lat": 39.964016},  //拐点1
    {"lng": 116.356248, "lat": 39.964127},  //十字路口点
    {"lng": 116.356194, "lat": 39.964485},  //三公寓交点
    {"lng": 116.3562, "lat": 39.964843},  //拐点2
    {"lng": 116.357096, "lat": 39.964876},  //北门拐点
    {"lng": 116.357122, "lat": 39.964506},  //北门-学10节点
    {"lng": 116.356696, "lat": 39.964512},   //<!-- 学10公寓 -->
    {"lng": 116.356194, "lat": 39.964485},  //三公寓交点
    {"lng": 116.355803, "lat": 39.964485},  //两公寓交点
    {"lng": 116.355794, "lat": 39.96473},   //<!-- 学11公寓 -->
        {"lng": 116.355794, "lat": 39.964339},  //<!-- 学9公寓 -->
        {"lng": 116.355803, "lat": 39.964485},  //两公寓交点
        {"lng":116.355222,"lat":39.964538},  //锦江大厦
    {"lng": 116.356249, "lat": 39.960452},  //<!-- 教3楼 -->
    {"lng": 116.355567, "lat": 39.960369},  //教3-西门节点
    {"lng": 116.355538, "lat": 39.961128},  //节点26
    {"lng":116.355313,"lat":39.961113},  //西门
        {"lng": 116.358694, "lat": 39.963313},  //节点4
        {"lng": 116.357171, "lat": 39.963268},  //补充路线点
    {"lng":116.361025,"lat":39.962397},  //东门
    {"lng": 116.360709, "lat": 39.962386},  //节点1
    {"lng":116.36069,"lat":39.962825},  //学29
        {"lng": 116.358757, "lat": 39.962312},  //节点2
        {"lng": 116.358745, "lat": 39.961966},  //节点教1-体育馆
        {"lng": 116.358771, "lat": 39.960745},  //节点---教2
        {"lng": 116.358653, "lat": 39.960736},  //节点--教2
        {"lng": 116.358659, "lat": 39.960518},  //节点-教2
        {"lng": 116.357933, "lat": 39.960588},   //<!-- 教2楼 -->
        {"lng": 116.357318, "lat": 39.960437},  //节点16
    {"lng": 116.355875, "lat": 39.963591},  //<!-- 学5公寓 -->
    {"lng": 116.355422, "lat": 39.963482},  //学5-西门节点
        {"lng": 116.357139, "lat": 39.963983},  //节点9
        {"lng": 116.357139, "lat": 39.96414},  //北门-综合食堂点
    {"lng":116.358105,"lat":39.964622},  //<!-- 学6公寓 -->
    {"lng": 116.358614, "lat": 39.964613},  //学6---科研楼
    {"lng": 116.358603, "lat": 39.964395},   //学6--科研楼
    {"lng": 116.358646, "lat": 39.964123},  //学6-科研楼
    {"lng":116.358984,"lat":39.964194},  //科研楼
        {"lng": 116.358603, "lat": 39.964395},   //学6--科研楼
        {"lng": 116.35753, "lat": 39.964366},  //学活x经管楼
        {"lng":116.357573,"lat":39.964132},  //学生活动中心
    {"lng":116.357487,"lat":39.964604},   //经管楼
    {"lng": 116.35753, "lat": 39.964366},  //学活x经管楼
    {"lng": 116.357122, "lat": 39.96434},  //北门-经管补充节点
        {"lng": 116.358646, "lat": 39.964123},  //学6-科研楼
        {"lng": 116.358662, "lat": 39.963848},  //节点6
    {"lng": 116.359354, "lat": 39.960752}, //补充节点
    {"lng": 116.358771, "lat": 39.960745},  //节点---教2
        {"lng": 116.358726, "lat": 39.96164},  //补充节点
        {"lng": 116.359229, "lat": 39.96165},  //节点3
    {"lng": 116.355538, "lat": 39.961128},  //节点26
    {"lng":116.356355,"lat":39.961179},  //毛主席雕像
    {"lng":116.357278,"lat":39.961204},  //毛主席雕像x主楼
    {"lng":116.358442,"lat":39.961286},  //主楼
        {"lng":116.358769,"lat":39.958856},  //-13号楼
        {"lng":116.358796,"lat":39.95856},  //--12号楼
        {"lng":116.359584,"lat":39.958581},  //-12号楼
        {"lng":116.359569,"lat":39.958445},  //12号楼
    {"lng":116.358726,"lat":39.95944},  //主干->幼儿园
    {"lng":116.35876,"lat":39.959213},  //5-20号楼
    {"lng":116.358766,"lat":39.958929},  //5--20号楼
    {"lng":116.358769,"lat":39.958856},  //-13号楼
    {"lng":116.359595,"lat":39.958869},  //13号楼
  ],
      ];

      // 计算两点之间的距离
      const calculateDistance = (lnglat1, lnglat2) => {
        const p1 = new AMap.LngLat(lnglat1.lng, lnglat1.lat);
        const p2 = new AMap.LngLat(lnglat2.lng, lnglat2.lat);
        return p1.distance(p2);
      };

      // 计算折线总长度
      const calculatePolylineDistance = (polyline) => {
        const path = polyline.getPath();
        let totalDistance = 0;
        for (let i = 0; i < path.length - 1; i++) {
          totalDistance += path[i].distance(path[i + 1]);
        }
        return totalDistance;
      };

      // 生成节点ID
      const getNodeId = (lng, lat) => {
        return `${lng.toFixed(6)}_${lat.toFixed(6)}`;
      };

      // 构建路径图数据结构
      const buildPathGraph = () => {
        const graph = {};
        
        // 添加所有路径段
        pathSegments.forEach(segment => {
          segment.forEach((point, index) => {
            if (index < segment.length - 1) {
              const from = segment[index];
              const to = segment[index + 1];
              
              const fromId = getNodeId(from.lng, from.lat);
              const toId = getNodeId(to.lng, to.lat);
              
              const distance = calculateDistance(from, to);
              
              // 双向连接
              if (!graph[fromId]) graph[fromId] = {};
              if (!graph[toId]) graph[toId] = {};
              
              graph[fromId][toId] = distance;
              graph[toId][fromId] = distance;
            }
          });
        });
        
        return graph;
      };

      // Dijkstra 算法计算最短路径
      const findShortestPath = (graph, startId, endId) => {
        const distances = {};
        const previous = {};
        const nodes = new Set();
        
        // 初始化
        for (const node in graph) {
          distances[node] = Infinity;
          previous[node] = null;
          nodes.add(node);
        }
        distances[startId] = 0;
        
        while (nodes.size) {
          // 找到距离最小的节点
          let minNode = null;
          for (const node of nodes) {
            if (minNode === null || distances[node] < distances[minNode]) {
              minNode = node;
            }
          }
          
          if (minNode === null || distances[minNode] === Infinity) break;
          
          // 如果找到终点，提前结束
          if (minNode === endId) break;
          
          nodes.delete(minNode);
          
          // 更新邻居距离
          for (const neighbor in graph[minNode]) {
            const alt = distances[minNode] + graph[minNode][neighbor];
            if (alt < distances[neighbor]) {
              distances[neighbor] = alt;
              previous[neighbor] = minNode;
            }
          }
        }
        
        // 构建路径
        const path = [];
        let currentNode = endId;
        while (currentNode !== null) {
          path.unshift(currentNode);
          currentNode = previous[currentNode];
        }
        
        return {
          path: path.length > 1 ? path : null,
          distance: distances[endId]
        };
      };

      AMapLoader.load({
        key: "7c7d5a73c64d04f57b5ae6d1051f0328",
        version: "2.0",
        plugins: ["AMap.Scale"],
        AMapUI: {
          version: "1.1",
          plugins: ["overlay/SimpleMarker"],
        },
        Loca: {
          version: "2.0",
        },
      })
      .then((AMap) => {
        const center = { lng: 116.358129, lat: 39.963747 };
        const features = [
          {"icon":"cir","color":"blue","name":"足球场","desc":"运动场所","lnglat":{"Q":39.96059658481289,"R":116.36011290013789,"lng":116.360113,"lat":39.960597},"offset":{"x":-9,"y":-31},"type":"Marker"},            {"iron":"cir","color":"blue","name":"体育馆","desc":"运动场所","lnglat":{"Q":39.96196167319275,"R":116.3595550006628,"lng":116.359555,"lat":39.961962},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"blue","name":"游泳馆","desc":"运动场所","lnglat":{"Q":39.961903778785505,"R":116.36070628792044,"lng":116.360706,"lat":39.961904},"offset":{"x":-9,"y":-31},"type":"Marker"},           {"icon":"cir","color":"blue","name":"篮球场","desc":"运动场所","lnglat":{"Q":39.96269732734458,"R":116.35903258949514,"lng":116.359033,"lat":39.962697},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"blue","name":"网球场","desc":"运动场所","lnglat":{"Q":39.96268910409068,"R":116.36001427799465,"lng":116.360014,"lat":39.962689},"offset":{"x":-9,"y":-31},"type":"Marker"},            {"icon":"cir","color":"green","name":"卫生间1","desc":"其他场所","lnglat":{"Q":39.96355474209914,"R":116.35615364313128,"lng":116.356154,"lat":39.963555},"offset":{"x":-9,"y":-31},"type":"Marker"}, 
          {"icon":"cir","color":"green","name":"卫生间2","desc":"其他场所","lnglat":{"Q":39.963587634692374,"R":116.35647014379504,"lng":116.35647,"lat":39.963588},"offset":{"x":-9,"y":-31},"type":"Marker"},          {"icon":"cir","color":"green","name":"卫生间3","desc":"其他场所","lnglat":{"Q":39.96357529997177,"R":116.35561183691027,"lng":116.355612,"lat":39.963575},"offset":{"x":-9,"y":-31},"type":"Marker"}, 
          {"icon":"cir","color":"green","name":"卫生间4","desc":"其他场所","lnglat":{"Q":39.96357529997177,"R":116.35700122117998,"lng":116.357001,"lat":39.963575},"offset":{"x":-9,"y":-31},"type":"Marker"},          {"icon":"cir","color":"green","name":"卫生间5","desc":"其他场所","lnglat":{"Q":39.96199232569276,"R":116.35685101747515,"lng":116.356851,"lat":39.961992},"offset":{"x":-9,"y":-31},"type":"Marker"}, 
          {"icon":"cir","color":"green","name":"卫生间6","desc":"其他场所","lnglat":{"Q":39.96195943233205,"R":116.35582104921343,"lng":116.355821,"lat":39.961959},"offset":{"x":-9,"y":-31},"type":"Marker"},          {"icon":"cir","color":"green","name":"卫生间7","desc":"其他场所","lnglat":{"Q":39.96037922281104,"R":116.35584381312134,"lng":116.355844,"lat":39.960379},"offset":{"x":-9,"y":-31},"type":"Marker"}, 
          {"icon":"cir","color":"green","name":"卫生间8","desc":"其他场所","lnglat":{"Q":39.960551918825125,"R":116.35758725032207,"lng":116.357587,"lat":39.960552},"offset":{"x":-9,"y":-31},"type":"Marker"},         {"icon":"cir","color":"green","name":"卫生间9","desc":"其他场所","lnglat":{"Q":39.96053547385615,"R":116.3585206563771,"lng":116.358521,"lat":39.960535},"offset":{"x":-9,"y":-31},"type":"Marker"}, 
          {"icon":"cir","color":"green","name":"卫生间10","desc":"其他场所","lnglat":{"Q":39.9618635614582,"R":116.357544336319,"lng":116.357544,"lat":39.961864},"offset":{"x":-9,"y":-31},"type":"Marker"},            {"icon":"cir","color":"green","name":"卫生间11","desc":"其他场所","lnglat":{"Q":39.961871784811414,"R":116.35843482971194,"lng":116.358435,"lat":39.961872},"offset":{"x":-9,"y":-31},"type":"Marker"}, 
          {"icon":"cir","color":"green","name":"卫生间12","desc":"其他场所","lnglat":{"Q":39.9629038088143,"R":116.35615495204928,"lng":116.356155,"lat":39.962904},"offset":{"x":-9,"y":-31},"type":"Marker"},          {"icon":"cir","color":"yellow","name":"食堂","desc":"餐饮场所","lnglat":{"Q":39.96393651414796,"R":116.35670638069507,"lng":116.356706,"lat":39.963937},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"yellow","name":"学生食堂","desc":"餐饮场所","lnglat":{"Q":39.963311555359546,"R":116.35928130134937,"lng":116.359281,"lat":39.963312},"offset":{"x":-9,"y":-31},"type":"Marker"},       {"icon":"cir","color":"yellow","name":"矮子食堂","desc":"餐饮场所","lnglat":{"Q":39.9635829187178,"R":116.3584766386449,"lng":116.358477,"lat":39.963583},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"blue","name":"物美超市","desc":"超市场所","lnglat":{"Q":39.96371037737594,"R":116.35809040054676,"lng":116.35809,"lat":39.96371},"offset":{"x":-9,"y":-31},"type":"Marker"},            {"icon":"cir","color":"red","name":"图书馆","desc":"图书馆","lnglat":{"Q":39.962793492058154,"R":116.35780072197315,"lng":116.357801,"lat":39.962793},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"学5公寓","desc":"建筑","lnglat":{"Q":39.96359114186422,"R":116.35587489590046,"lng":116.355875,"lat":39.963591},"offset":{"x":-9,"y":-31},"type":"Marker"},               {"icon":"cir","color":"red","name":"学3公寓","desc":"建筑","lnglat":{"Q":39.962849385410124,"R":116.35587314173574,"lng":116.355873,"lat":39.962849},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"学4公寓","desc":"建筑","lnglat":{"Q":39.96293161565607,"R":116.3567368130386,"lng":116.356737,"lat":39.962932},"offset":{"x":-9,"y":-31},"type":"Marker"},                {"icon":"cir","color":"red","name":"学1公寓","desc":"建筑","lnglat":{"Q":39.96245877857028,"R":116.3559267859161,"lng":116.355927,"lat":39.962459},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"学2公寓","desc":"建筑","lnglat":{"Q":39.962450555287674,"R":116.35675290629268,"lng":116.356753,"lat":39.962451},"offset":{"x":-9,"y":-31},"type":"Marker"},              {"icon":"cir","color":"red","name":"教4楼自动化学院","desc":"建筑","lnglat":{"Q":39.96192837584543,"R":116.35635593801737,"lng":116.356356,"lat":39.961928},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"教1楼","desc":"建筑","lnglat":{"Q":39.96193248751823,"R":116.3579813566804,"lng":116.357981,"lat":39.961932},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"学8公寓","desc":"建筑","lnglat":{"Q":39.96357727044354,"R":116.3566921971738,"lng":116.356692,"lat":39.963577},"offset":{"x":-9,"y":-31},"type":"Marker"},                {"icon":"cir","color":"red","name":"教3楼","desc":"建筑","lnglat":{"Q":39.960452269324755,"R":116.35624864965678,"lng":116.356249,"lat":39.960452},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"教2楼","desc":"建筑","lnglat":{"Q":39.96058795732654,"R":116.35793307691813,"lng":116.357933,"lat":39.960588},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"学9公寓","desc":"建筑","lnglat":{"Q":39.9643394440469,"R":116.35579442963001,"lng":116.355794,"lat":39.964339},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"学11公寓","desc":"建筑","lnglat":{"Q":39.96473003808679,"R":116.35579442963001,"lng":116.355794,"lat":39.96473},"offset":{"x":-9,"y":-31},"type":"Marker"},               {"icon":"cir","color":"red","name":"学10公寓","desc":"建筑","lnglat":{"Q":39.96451212800289,"R":116.35669565185901,"lng":116.356696,"lat":39.964512},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"学29公寓","desc":"建筑","lnglat":{"Q":39.96282478765363,"R":116.36069019466635,"lng":116.36069,"lat":39.962825},"offset":{"x":-9,"y":-31},"type":"Marker"},               {"icon":"cir","color":"red","name":"科研楼","desc":"建筑","lnglat":{"Q":39.96419394308507,"R":116.35898430973288,"lng":116.358984,"lat":39.964194},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"学6公寓","desc":"建筑","lnglat":{"Q":39.964621541565144,"R":116.35810454517599,"lng":116.358105,"lat":39.964622},"offset":{"x":-9,"y":-31},"type":"Marker"},              {"icon":"cir","color":"red","name":"学生活动中心","desc":"建筑","lnglat":{"Q":39.964132270006715,"R":116.35757346779104,"lng":116.357573,"lat":39.964132},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"purple","name":"时光广场","desc":"景点","lnglat":{"Q":39.96239396571376,"R":116.35740486145022,"lng":116.357405,"lat":39.962394},"offset":{"x":-9,"y":-31},"type":"Marker"},              {"icon":"cir","color":"red","name":"北邮锦江大厦","desc":"建筑","lnglat":{"Q":39.96453805111626,"R":116.35522165328263,"lng":116.355222,"lat":39.964538},"offset":{"x":0,"y":0},"type":"Marker"}, {"icon":"cir","color":"red","name":"学13公寓","desc":"建筑","lnglat":{"Q":39.962996215227164,"R":116.3553074839711,"lng":116.355307,"lat":39.962996},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"西门","desc":"建筑","lnglat":{"Q":39.96111307249576,"R":116.35531284838913,"lng":116.355313,"lat":39.961113},"offset":{"x":-9,"y":-31},"type":"Marker"}, 
          {"icon":"cir","color":"red","name":"北门","desc":"建筑","lnglat":{"Q":39.964883897605866,"R":116.35706343904138,"lng":116.357063,"lat":39.964884},"offset":{"x":-9,"y":-31},"type":"Marker"},                 {"icon":"cir","color":"red","name":"东门","desc":"建筑","lnglat":{"Q":39.96239716354554,"R":116.36102453470232,"lng":116.361025,"lat":39.962397},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"南门","desc":"建筑","lnglat":{"Q":39.95825249590828,"R":116.35799900159236,"lng":116.357999,"lat":39.958252},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"经管楼","desc":"建筑","lnglat":{"Q":39.96460431638768,"R":116.35748722404242,"lng":116.357487,"lat":39.964604},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"purple","name":"毛主席雕像","desc":"景点","lnglat":{"Q":39.96117934211462,"R":116.35635533720256,"lng":116.356355,"lat":39.961179},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"red","name":"主楼","desc":"建筑","lnglat":{"Q":39.961286246698734,"R":116.35844209581614,"lng":116.358442,"lat":39.961286},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"blue","name":"水果店","desc":"超市场所","lnglat":{"Q":39.963716218882766,"R":116.35844209849836,"lng":116.358442,"lat":39.963716},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"purple","name":"打印店","desc":"服务场所","lnglat":{"Q":39.963716218882766,"R":116.35830262362958,"lng":116.358303,"lat":39.963716},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"purple","name":"瑞幸咖啡","desc":"咖啡馆","lnglat":{"Q":39.9636997787864,"R":116.35814705014229,"lng":116.358147,"lat":39.9637},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"purple","name":"澡堂","desc":"服务场所","lnglat":{"Q":39.964045149493494,"R":116.357374573946,"lng":116.357375,"lat":39.964045},"offset":{"x":-9,"y":-31},"type":"Marker"}, 
{"icon":"cir","color":"purple","name":"理发店","desc":"服务场所","lnglat":{"Q":39.96401225712036,"R":116.35775008320809,"lng":116.35775,"lat":39.964012},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"green","name":"卫生间1（图书馆）","desc":"其他场所","lnglat":{"Q":39.96305425981091,"R":116.35783054947854,"lng":116.357831,"lat":39.963054},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"green","name":"卫生间2（图书馆）","desc":"其他场所","lnglat":{"Q":39.962548530495916,"R":116.35786810040474,"lng":116.357868,"lat":39.962549},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"green","name":"卫生间（体育馆）","desc":"其他场所","lnglat":{"Q":39.96194000468345,"R":116.3598261089623,"lng":116.359826,"lat":39.96194},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"red","name":"家属区10号楼","desc":"建筑","lnglat":{"Q":39.95950585344288,"R":116.35608711093664,"lng":116.356087,"lat":39.959506},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区7号楼","desc":"建筑","lnglat":{"Q":39.95905766374458,"R":116.35608174651861,"lng":116.356082,"lat":39.959058},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区8号楼","desc":"建筑","lnglat":{"Q":39.95869170748171,"R":116.35606029421092,"lng":116.35606,"lat":39.958692},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区16号楼","desc":"建筑","lnglat":{"Q":39.95912345221409,"R":116.3554433861375,"lng":116.355443,"lat":39.959123},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区15号楼","desc":"建筑","lnglat":{"Q":39.95948529331875,"R":116.35557213217021,"lng":116.355572,"lat":39.959485},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区9号楼","desc":"建筑","lnglat":{"Q":39.958708154950024,"R":116.35694542318583,"lng":116.356945,"lat":39.958708},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区5号楼","desc":"建筑","lnglat":{"Q":39.95863825318235,"R":116.35818996816874,"lng":116.35819,"lat":39.958638},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区4号楼","desc":"建筑","lnglat":{"Q":39.95926325468604,"R":116.3581631460786,"lng":116.358163,"lat":39.959263},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"北京邮电大学幼儿园","desc":"建筑","lnglat":{"Q":39.95947706967853,"R":116.3591716566682,"lng":116.359172,"lat":39.959477},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区20号楼","desc":"建筑","lnglat":{"Q":39.95918924164825,"R":116.35913947016002,"lng":116.359139,"lat":39.959189},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区13号楼","desc":"建筑","lnglat":{"Q":39.95886851755885,"R":116.35959544569255,"lng":116.359595,"lat":39.958869},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"家属区12号楼","desc":"建筑","lnglat":{"Q":39.95844499395424,"R":116.3595686249435,"lng":116.359569,"lat":39.958445},"offset":{"x":-9,"y":-31},"type":"Marker"},
{"icon":"cir","color":"purple","name":"校医院","desc":"服务场所","lnglat":{"Q":39.95992114689031,"R":116.35689177900554,"lng":116.356892,"lat":39.959921},"offset":{"x":-9,"y":-31},"type":"Marker"},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "足球场-体育馆路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.360113, "lat": 39.960597},  //<!-- 足球场 -->
    {"lng": 116.359379, "lat": 39.960564}, //节点1
    {"lng": 116.359354, "lat": 39.960752}, //补充节点
    {"lng": 116.359331, "lat": 39.96165},  //节点2
    {"lng": 116.359229, "lat": 39.96165},  //节点3
    {"lng": 116.359239, "lat": 39.961983},  //节点4
    {"lng": 116.359555, "lat": 39.961962},  //<!-- 体育馆 -->
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2, "strokeColor":"#19A4EB", "strokeOpacity":0.8,  "name": "游泳馆-篮球场-网球场路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.360706, "lat": 39.961904},  //<!-- 游泳馆 -->
    {"lng": 116.360709, "lat": 39.962386},  //节点1
    {"lng": 116.358757, "lat": 39.962312},  //节点2
    {"lng": 116.358725, "lat": 39.962669},  //节点3
    {"lng": 116.359033, "lat": 39.962697},  //<!-- 篮球场 -->
    {"lng": 116.360014, "lat": 39.962689}   //<!-- 网球场 -->
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "篮球场-学生食堂路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358725, "lat": 39.962669},  //节点3
    {"lng": 116.358694, "lat": 39.963313},  //节点4
    {"lng": 116.359281, "lat": 39.963312},  //<!-- 学生食堂 -->
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "学生食堂-矮子食堂路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358694, "lat": 39.963313},  //节点4
    {"lng": 116.3587, "lat": 39.963601},  //节点5
    {"lng": 116.358477, "lat": 39.963583}  // <!-- 矮子食堂 -->
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "矮子食堂-物美超市路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.3587, "lat": 39.963601},  //节点5
    {"lng": 116.358662, "lat": 39.963848},  //节点6
    {"lng": 116.358174, "lat": 39.963844},  //节点7
    {"lng": 116.35809, "lat": 39.96371},    //<!-- 物美超市 -->
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "物美超市-综合食堂路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358174, "lat": 39.963844},  //节点7
    {"lng": 116.357149, "lat": 39.963803},  //节点8
    {"lng": 116.357139, "lat": 39.963983},  //节点9
    {"lng": 116.356706, "lat": 39.963937},  //<!-- 矮子食堂 -->
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "学8公寓路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.357149, "lat": 39.963803},  //节点8
    {"lng": 116.357175, "lat": 39.963553},  //节点10
    {"lng": 116.356692, "lat": 39.963577},  //学8公寓
    {"lng": 116.356258, "lat": 39.963655},  //节点12
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "学5公寓路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.357149, "lat": 39.963803},  //节点8
    {"lng": 116.356252, "lat": 39.963758},  //节点11
    {"lng": 116.356258, "lat": 39.963655},  //节点12
    {"lng": 116.355875, "lat": 39.963591},  //<!-- 学5公寓 -->
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "主干-教3楼路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.357175, "lat": 39.963553},  //节点10
    {"lng": 116.357211, "lat": 39.962904},  //节点13
    {"lng": 116.357248, "lat": 39.962246},  //节点14
    {"lng": 116.357253, "lat": 39.961991},  //节点14.5
    {"lng": 116.35728, "lat": 39.961736},  //节点15
    {"lng":116.357278,"lat":39.961204},  //毛主席雕像x主楼
    {"lng": 116.357318, "lat": 39.960437},  //节点16
    {"lng": 116.356249, "lat": 39.960452},  //<!-- 教3楼 -->
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "主干-西门路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.356258, "lat": 39.963655},  //节点12
    {"lng": 116.356262, "lat": 39.962916},  //节点21
    {"lng": 116.356268, "lat": 39.962472},  //节点22
    {"lng": 116.356295, "lat": 39.96223},  //节点23
    {"lng": 116.355495, "lat": 39.962217},  //节点24
    {"lng": 116.35549, "lat": 39.961933},  //节点25
    {"lng": 116.355538, "lat": 39.961128},  //节点26
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "学1-东门路段补充路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358757, "lat": 39.962312},  //节点2
    {"lng": 116.357248, "lat": 39.962246},  //节点14
    {"lng": 116.356295, "lat": 39.96223},  //节点23
    //检测
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "教4楼-教1楼路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.35549, "lat": 39.961933},  //节点25
    {"lng": 116.356356, "lat": 39.961928},  //<!-- 教4楼 -->
    {"lng": 116.357253, "lat": 39.961991},  //节点14.5
    {"lng": 116.357981, "lat": 39.961932},  //<!-- 教1楼 -->
    {"lng": 116.358745, "lat": 39.961966},  //节点教1-体育馆
    {"lng": 116.359239, "lat": 39.961983},  //节点4
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "学13-学3-学4-图书馆路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.357801, "lat": 39.962793},  //<!-- 图书馆 -->
    {"lng": 116.357211, "lat": 39.962904},  //节点13
    {"lng": 116.356737, "lat": 39.962932},  //<!-- 学4公寓 -->
    {"lng": 116.356262, "lat": 39.962916},  //节点21
    {"lng": 116.355873, "lat": 39.962849},  //<!-- 学3公寓 -->
    {"lng": 116.355443, "lat": 39.962865},  //学3-西门节点
    {"lng":116.355307,"lat":39.962996},  //学13公寓

  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "西门-学11路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.355495, "lat": 39.962217},  //节点24
    {"lng": 116.355443, "lat": 39.962865},  //学3-西门节点
    {"lng": 116.355422, "lat": 39.963482},  //学5-西门节点
    {"lng": 116.355417, "lat": 39.964016},  //拐点1
    {"lng": 116.356248, "lat": 39.964127},  //十字路口点
    {"lng": 116.356194, "lat": 39.964485},  //三公寓交点
    {"lng": 116.3562, "lat": 39.964843},  //拐点2
    {"lng": 116.357096, "lat": 39.964876},  //北门拐点
    {"lng": 116.357122, "lat": 39.964506},  //北门-学10节点
    {"lng": 116.356696, "lat": 39.964512},   //<!-- 学10公寓 -->
    {"lng": 116.356194, "lat": 39.964485},  //三公寓交点
    {"lng": 116.355803, "lat": 39.964485},  //两公寓交点
    {"lng": 116.355794, "lat": 39.96473},   //<!-- 学11公寓 -->
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "北门-学5x学8路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.357063,"lat":39.964884},  //北门
    {"lng": 116.357096, "lat": 39.964876},  //北门拐点
    {"lng": 116.357122, "lat": 39.964506},  //北门-学10节点
    {"lng": 116.357122, "lat": 39.96434},  //北门-经管补充节点
    {"lng": 116.357139, "lat": 39.96414},  //北门-综合食堂点
    {"lng": 116.356248, "lat": 39.964127},  //十字路口点
    {"lng": 116.356252, "lat": 39.963758},  //节点11
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "锦江-学9路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.355794, "lat": 39.964339},  //<!-- 学9公寓 -->
    {"lng": 116.355803, "lat": 39.964485},  //两公寓交点
    {"lng":116.355222,"lat":39.964538},  //锦江大厦
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "西门-教3路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.356249, "lat": 39.960452},  //<!-- 教3楼 -->
    {"lng": 116.355567, "lat": 39.960369},  //教3-西门节点
    {"lng": 116.355538, "lat": 39.961128},  //节点26
    {"lng":116.355313,"lat":39.961113}  //西门
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "补充路线1",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358694, "lat": 39.963313},  //节点4
    {"lng": 116.357171, "lat": 39.963268},  //补充路线点
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "东门-学29路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.361025,"lat":39.962397},  //东门
    {"lng": 116.360709, "lat": 39.962386},  //节点1
    {"lng":116.36069,"lat":39.962825},  //学29
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "教2-篮球x体育馆路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358757, "lat": 39.962312},  //节点2
    {"lng": 116.358745, "lat": 39.961966},  //节点教1-体育馆
    {"lng": 116.358726, "lat": 39.96164},  //补充节点
    {"lng": 116.358771, "lat": 39.960745},  //节点---教2
    {"lng": 116.358653, "lat": 39.960736},  //节点--教2
    {"lng": 116.358659, "lat": 39.960518},  //节点-教2
    {"lng": 116.357933, "lat": 39.960588},   //<!-- 教2楼 -->
    {"lng": 116.357318, "lat": 39.960437},  //节点16
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "补充路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.355875, "lat": 39.963591},  //<!-- 学5公寓 -->
    {"lng": 116.355422, "lat": 39.963482},  //学5-西门节点
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "补充路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.357139, "lat": 39.963983},  //节点9
    {"lng": 116.357139, "lat": 39.96414},  //北门-综合食堂点
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "学6-科研楼路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.358105,"lat":39.964622},  //<!-- 学6公寓 -->
    {"lng": 116.358614, "lat": 39.964613},  //学6---科研楼
    {"lng": 116.358603, "lat": 39.964395},   //学6--科研楼
    {"lng": 116.358646, "lat": 39.964123},  //学6-科研楼
    {"lng":116.358984,"lat":39.964194},  //科研楼
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "学活路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358603, "lat": 39.964395},   //学6--科研楼
    {"lng": 116.35753, "lat": 39.964366},  //学活x经管楼
    {"lng":116.357573,"lat":39.964132},  //学生活动中心
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "经管楼路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.357487,"lat":39.964604},   //经管楼
    {"lng": 116.35753, "lat": 39.964366},  //学活x经管楼
    {"lng": 116.357122, "lat": 39.96434},  //北门-经管补充节点
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "补充路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358646, "lat": 39.964123},  //学6-科研楼
    {"lng": 116.358662, "lat": 39.963848},  //节点6

  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{"strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "补充路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.359354, "lat": 39.960752}, //补充节点
    {"lng": 116.358771, "lat": 39.960745},  //节点---教2
  ],
  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "补充路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng": 116.358726, "lat": 39.96164},  //补充节点
    {"lng": 116.359229, "lat": 39.96165},  //节点3
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "毛主席雕像-西门路线",  "desc": "场所",
  "path": [
    {"lng":116.356355,"lat":39.961179},  //毛主席雕像
    {"lng":116.357278,"lat":39.961204},  //毛主席雕像x主楼
    {"lng":116.358442,"lat":39.961286},  //主楼
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "南门路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.357999,"lat":39.958252},  //南门
    {"lng":116.357997,"lat":39.958461},  //-南门
    {"lng":116.357466,"lat":39.958461},  //--南门
    {"lng":116.357423,"lat":39.958753},  //---南门
    {"lng":116.357423,"lat":39.958901}, //----南门
    {"lng":116.357391,"lat":39.959407}, //-----南门
    {"lng":116.357353, "lat": 39.959786},  //南门主干-校医院
    {"lng": 116.357318, "lat": 39.960437},  //节点16
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "南门-9-15-6-7路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.357423,"lat":39.958753},  //---南门
    {"lng":116.356945,"lat":39.958708},  //9号楼
    {"lng":116.356473,"lat":39.958737},  //8-9
    {"lng":116.35606,"lat":39.958692},  //8号楼
    {"lng":116.355631, "lat": 39.958692},  //拐点
    {"lng":116.355631, "lat": 39.959099},  //3叉点
    {"lng":116.355572,"lat":39.959485},  //15号楼
    {"lng":116.356087,"lat":39.959506},  //6号楼
    {"lng":116.356447,"lat":39.959494},  //拐拐点
    {"lng":116.356473,"lat":39.959107},  //7-6拐点
    {"lng":116.356082,"lat":39.959058},  //7号楼
    {"lng":116.355631, "lat": 39.959099},  //3叉点
    {"lng":116.355443,"lat":39.959123},  //16号楼
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "南门-9-15-6-7补充路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.356892,"lat":39.959921}, //校医院
    {"lng":116.35695,"lat":39.959749}, //-校医院
    {"lng":116.356452,"lat":39.959695}, //--校医院
    {"lng":116.356447,"lat":39.959494},  //拐拐点
    {"lng":116.356473,"lat":39.959107},  //7-6拐点
    {"lng":116.356473,"lat":39.958737},  //8-9
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "4号楼路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.357423,"lat":39.958901}, //----南门
    {"lng":116.358126,"lat":39.958918},  //4-5号楼中间点
    {"lng":116.358163,"lat":39.959263},  //4号楼

  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "5号楼-20路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.35819,"lat":39.958638},  //5号楼
    {"lng":116.358126,"lat":39.958918},  //4-5号楼中间点
    {"lng":116.358766,"lat":39.958929},  //5--20号楼
    {"lng":116.35876,"lat":39.959213},  //5-20号楼
    {"lng":116.359139,"lat":39.959189},  //20号楼
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "南门主干-幼儿园路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.357391,"lat":39.959407}, //-----南门
    {"lng":116.358726,"lat":39.95944},  //主干->幼儿园
    {"lng":116.359172,"lat":39.959477},  //幼儿园
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "13号楼路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.358726,"lat":39.95944},  //主干->幼儿园
    {"lng":116.35876,"lat":39.959213},  //5-20号楼
    {"lng":116.358766,"lat":39.958929},  //5--20号楼
    {"lng":116.358769,"lat":39.958856},  //-13号楼
    {"lng":116.359595,"lat":39.958869},  //13号楼
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "12号楼路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.358769,"lat":39.958856},  //-13号楼
    {"lng":116.358796,"lat":39.95856},  //--12号楼
    {"lng":116.359584,"lat":39.958581},  //-12号楼
    {"lng":116.359569,"lat":39.958445},  //12号楼
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "南门-12号楼路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.357997,"lat":39.958461},  //-南门
    {"lng":116.358796,"lat":39.95856},  //--12号楼
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
{  "strokeWeight": 2,  "strokeColor":"#19A4EB",  "strokeOpacity":0.8,  "name": "南门主干-校医院补充路线",  "desc": "连接主要运动场所",
  "path": [
    {"lng":116.357353, "lat": 39.959786},  //南门主干-校医院
    {"lng":116.35695,"lat":39.959749}, //-校医院
  ],  "lnglat": {"lng": 116.360014, "lat": 39.962689},  "type": "Polyline"
},
        ];

        map = new AMap.Map("mapContainer", {
          center: new AMap.LngLat(center.lng, center.lat),
          keyboardEnable: true,
          dragEnable: true,
          scrollWheel: true,
          doubleClickZoom: true
        });
        
        // 将局部变量赋值给实例属性，确保在其他方法中可以访问
        this.map = map;

        infoWindow = new AMap.InfoWindow({ autoMove: true, isCustom: false });
        this.infoWindow = infoWindow;

        map.on('error', function(e) {
          showDebugInfo('地图加载错误: ' + JSON.stringify(e));
        });

        map.on('complete', function() {
          loadFeatures();

          setTimeout(() => {
            if (markersLoaded) {
              adjustMapView();
            } else {
              setTimeout(adjustMapView, 1000);
            }
          }, 500);
        });

        window.addEventListener('resize', () => {
          if (markersLoaded) {
            adjustMapView();
          }
        });

        const loadFeatures = () => {
          for (let feature, data, i = 0, len = features.length, j, jl, path; i < len; i++) {
            data = features[i];
            try {
              switch (data.type) {
                case "Marker":
                  const markerContent = document.createElement('div');
                  markerContent.className = `map-marker map-marker-${data.color}`;
                  markerContent.innerHTML = data.name.charAt(0);

                  feature = new AMap.Marker({
                    map: map,
                    position: new AMap.LngLat(data.lnglat.lng, data.lnglat.lat),
                    zIndex: 3,
                    extData: data,
                    offset: new AMap.Pixel(data.offset.x, data.offset.y),
                    title: data.name,
                    content: markerContent
                  });

                  // 根据筛选条件显示或隐藏标记点
                  if (this.filterType && data.desc!== this.filterType) {
                    feature.hide();
                  }

                  allMarkers.push(feature);
                  break;
                case "Polyline":
                  for (j = 0, jl = data.path.length, path = []; j < jl; j++) {
                    path.push(new AMap.LngLat(data.path[j].lng, data.path[j].lat));
                  }
                  feature = new AMap.Polyline({
                    map: map,
                    path: path,
                    extData: data,
                    zIndex: 2,
                    strokeWeight: data.strokeWeight,
                    strokeColor: data.strokeColor,
                    strokeOpacity: data.strokeOpacity
                  });
                  // 初始时隐藏所有折线
                  feature.hide();
                  allPolylines.push(feature);
                  
                  // 将路径转换为点到点形式并存储
                  const segment = [];
                  for (let k = 0; k < data.path.length - 1; k += 2) {
                    const point1 = data.path[k];
                    const point2 = data.path[k + 1];
                    segment.push(point1, point2);
                  }
                  pathSegments.push(segment);
                  break;
                default:
                  feature = null;
              }
              if (feature) {
                feature.on('click', mapFeatureClick);
              }
            } catch (error) {
              showDebugInfo(`添加要素 ${data.name} 失败: ${error.message}`);
            }
          }

          this.allMarkers = allMarkers;
          this.allPolylines = allPolylines;
          this.markersLoaded = true;
          
          // 确保 graph 也被正确赋值给实例属性
          this.graph = buildPathGraph();
          
          adjustMapView();
        };

        const adjustMapView = () => {
          if (!this.markersLoaded || this.allMarkers.length === 0) {
            showDebugInfo('无法调整视野：标记未加载或没有标记');
            return;
          }

          try {
            const visibleMarkers = this.allMarkers.filter(marker => 
              marker.getVisible() && 
              (!this.filterType || marker.getExtData().desc === this.filterType)
            );
            
            if (visibleMarkers.length > 0) {
              map.setFitView(visibleMarkers, false, [80, 80, 80, 80]);
            }
          } catch (error) {
            map.setZoom(15);
          }
        };

        const mapFeatureClick = (e) => {
          const extData = e.target.getExtData();
          infoWindow.setContent("<div class='myinfowindow'><h5>" + extData.name + "</h5><div>" + extData.desc + "</div></div>");
          infoWindow.open(map, e.lnglat);

          const selectedLngLat = e.target.getExtData().lnglat;
          const nearbyMarkers = [];

          allMarkers.forEach((marker) => {
            if (marker !== e.target) {
              const markerData = marker.getExtData();
              if (!this.filterType || markerData.desc === this.filterType) {
                const distance = calculateDistance(selectedLngLat, markerData.lnglat);
                nearbyMarkers.push({ name: markerData.name, distance });
              }
            }
          });

          nearbyMarkers.sort((a, b) => a.distance - b.distance);
          this.$emit('nearbyMarkersChanged', nearbyMarkers);
        };

        this.updateMarkersVisibility = (filterType) => {
          this.allMarkers.forEach((marker) => {
            const markerData = marker.getExtData();
            if (filterType === '' || markerData.desc === filterType) {
              marker.show();
            } else {
              marker.hide();
            }
          });
          adjustMapView();
          
          // 如果有选中的起点和终点，重新显示路线
          if (this.startMarker && this.endMarker) {
            this.findRoute(this.startMarker, this.endMarker);
          }
        };

        // 查找并显示两点之间的路线
        this.findRoute = (start, end) => {
          // 检查地图实例是否已加载
          if (!this.map) {
            console.error('地图实例未加载完成，无法规划路径');
            return;
          }
          
          // 先隐藏所有折线
          allPolylines.forEach(polyline => polyline.hide());
          
          const startMarker = allMarkers.find(marker => 
            marker.getExtData().name === start && marker.getVisible()
          );
          
          const endMarker = allMarkers.find(marker => 
            marker.getExtData().name === end && marker.getVisible()
          );

          if (!startMarker || !endMarker) {
            //showDebugInfo('未找到起点或终点标记点');
            this.$emit('routeDistance', {
              start,
              end,
              distance: 0,
              message: `未找到从 ${start} 到 ${end} 的路线`
            });
            return;
          }

          const startLngLat = startMarker.getExtData().lnglat;
          const endLngLat = endMarker.getExtData().lnglat;
          
          const startId = getNodeId(startLngLat.lng, startLngLat.lat);
          const endId = getNodeId(endLngLat.lng, endLngLat.lat);
          
          // 构建路径图
          const graph = buildPathGraph();
          
          // 使用Dijkstra算法查找最短路径
          const result = findShortestPath(graph, startId, endId);
          
          if (result.path) {
            // 将节点ID转换为坐标
            const pathCoords = result.path.map(nodeId => {
              const [lng, lat] = nodeId.split('_').map(Number);
              return new AMap.LngLat(lng, lat);
            });
            
            // 创建导航路径
            const routePolyline = new AMap.Polyline({
              map: map,
              path: pathCoords,
              strokeColor: "#FF0000",
              strokeWeight: 6,
              strokeOpacity: 0.8
            });
            
            // 调整地图视野
            map.setFitView([startMarker, endMarker, routePolyline]);
            
            // 触发事件，传递距离信息
            this.$emit('routeDistance', {
              start,
              end,
              distance: result.distance,
              message: `从 ${start} 到 ${end} 的距离是 ${result.distance.toFixed(2)} 米`
            });
          } else {
            // 如果找不到路径，计算直线距离
            const directDistance = calculateDistance(startLngLat, endLngLat);
            showDebugInfo(`未找到从 ${start} 到 ${end} 的路线，直线距离为 ${directDistance.toFixed(2)} 米`);
            
            this.$emit('routeDistance', {
              start,
              end,
              distance: directDistance,
              message: `从 ${start} 到 ${end} 的直线距离是 ${directDistance.toFixed(2)} 米`
            });
          }

          // 这里不需要额外的事件触发，因为已经在上面触发了 routeDistance 事件
        };

        // graph 已在 loadFeatures 方法中构建并赋值给实例属性

        // 多目的地路径规划方法
        this.findRouteMultiple = (start, ends) => {

          // 检查标记点是否已加载
          if (!this.markersLoaded) {
            showDebugInfo('标记点尚未加载完成，请稍候再试');
            return;
          }
          
          // 检查地图实例是否已加载
          if (!this.map) {
            console.error('地图实例未加载完成，无法规划路径');
            return;
          }
          // 先隐藏所有已有的折线
          this.allPolylines.forEach(polyline => polyline.hide());
          
          // 获取起点标记
          const startMarker = this.allMarkers.find(marker =>
            marker.getExtData().name === start && marker.getVisible()
          );
          if (!startMarker) {
            showDebugInfo(`起点${start}未找到`);
            return;
          }
          
          // 获取所有目的地标记
          const endMarkers = [];
          for (let end of ends) {
            const marker = this.allMarkers.find(m => 
              m.getExtData().name === end && m.getVisible()
            );
            if (marker) {
              endMarkers.push(marker);
            } else {
              showDebugInfo(`目的地${end}未找到`);
              return;
            }
          }
          
          // 构建点集：起点、所有目的地
          const points = [startMarker, ...endMarkers];
          const n = points.length;
          
          // 计算距离矩阵
          const distanceMatrix = new Array(n).fill().map(() => new Array(n).fill(0));
          for (let i = 0; i < n; i++) {
            for (let j = i + 1; j < n; j++) {
              const fromId = getNodeId(
                points[i].getExtData().lnglat.lng,
                points[i].getExtData().lnglat.lat
              );
              const toId = getNodeId(
                points[j].getExtData().lnglat.lng,
                points[j].getExtData().lnglat.lat
              );
              
              const result = findShortestPath(this.graph, fromId, toId);
              const dist = result.distance;
              
              distanceMatrix[i][j] = dist;
              distanceMatrix[j][i] = dist;
            }
          }
          
          // 计算最佳路径顺序（TSP近似算法 - 最近邻法）
          let current = 0; // 起点
          const visited = new Set([0]);
          const order = [0]; // 起点始终为第一个
          let totalDistance = 0;
          
          while (visited.size < n) {
            let minDist = Infinity;
            let next = -1;
            
            for (let i = 1; i < n; i++) {
              if (!visited.has(i) && distanceMatrix[current][i] < minDist) {
                minDist = distanceMatrix[current][i];
                next = i;
              }
            }
            
            if (next !== -1) {
              totalDistance += minDist;
              order.push(next);
              visited.add(next);
              current = next;
            }
          }
          
          // 返回起点
          totalDistance += distanceMatrix[current][0];
          order.push(0);
          
          // 绘制完整路径
          let fullPath = [];
          let lastPoint = points[order[0]];
          
          for (let i = 1; i < order.length; i++) {
            const fromId = getNodeId(
              lastPoint.getExtData().lnglat.lng,
              lastPoint.getExtData().lnglat.lat
            );
            const toId = getNodeId(
              points[order[i]].getExtData().lnglat.lng,
              points[order[i]].getExtData().lnglat.lat
            );
            
            const result = findShortestPath(this.graph, fromId, toId);
            if (result.path) {
              // 转换节点ID为坐标
              const segmentPath = result.path.map(nodeId => {
                const [lng, lat] = nodeId.split('_').map(Number);
                return new AMap.LngLat(lng, lat);
              });
              
              // 避免重复点（跳过第一个点）
              if (fullPath.length > 0 && fullPath[fullPath.length - 1].equals(segmentPath[0])) {
                fullPath = fullPath.concat(segmentPath.slice(1));
              } else {
                fullPath = fullPath.concat(segmentPath);
              }
            }
            
            lastPoint = points[order[i]];
          }
          
          // 创建完整路径折线
          const routePolyline = new AMap.Polyline({
            map: this.map,
            path: fullPath,
            strokeColor: "#FF0000",
            strokeWeight: 6,
            strokeOpacity: 0.8
          });
          
          // 调整地图视野
          if (this.map) {
            this.map.setFitView(routePolyline);
          } else {
            console.error('地图实例不存在，无法调整视野');
          }
          
          // 构建导航信息
          const pathNames = order.map(idx => idx === 0 ? start : points[idx].getExtData().name);
          const message = `最佳路径：${pathNames.join(' → ')}\n总距离：${totalDistance.toFixed(2)}米`;
          
          // 触发事件
          this.$emit('routeDistance', {
            totalDistance,
            message,
            path: pathNames
          });
        };
      })
      .catch((e) => {
        console.error(e);
      });
    }
  }
}
</script>

<!-- 样式保持不变 -->
<style scoped>
body {
  margin: 0;
  font: 13px/1.5 "Microsoft YaHei", "Helvetica Neue", "Sans-Serif";
}
.my-map {
  margin: 0 auto;
  width: 90vw;
  height: 80vh;
}
.amap-container {
  height: 100%;
}
.myinfowindow {
  width: 240px;
  min-height: 50px;
}
.myinfowindow h5 {
  height: 20px;
  line-height: 20px;
  overflow: hidden;
  font-size: 14px;
  font-weight: bold;
  width: 220px;
  text-overflow: ellipsis;
  word-break: break-all;
  white-space: nowrap;
}
.myinfowindow div {
  margin-top: 10px;
  min-height: 40px;
  line-height: 20px;
  font-size: 13px;
  color: #6f6f6f;
}
</style>

<style>
  .map-marker {
    position: absolute;
    width: 24px;
    height: 24px;
    border-radius: 50%;
    text-align: center;
    line-height: 24px;
    color: white;
    font-weight: bold;
    font-size: 12px;
    box-shadow: 0 2px 6px rgba(0,0,0,0.3);
    cursor: pointer;
  }
  .map-marker-blue {
    background-color: #1E90FF;
  }
  .map-marker-yellow {
    background-color: #FFD700;
    color: #333;
  }
  .map-marker-red {
    background-color: #FF4500;
  }
  .map-marker-green {
    background-color: #48f897;
  }
    .map-marker-purple {
    background-color: #ad6ef9;
  }
</style>