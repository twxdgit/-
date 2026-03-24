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
      if (newValue && this.endMarker) {
        this.findRoute(newValue, this.endMarker);
      }else if (newValue && this.endPlaces && this.endPlaces.length > 0) {
        this.findRouteMultiple(newValue, this.endPlaces);
      }
    },
    endMarker(newValue) {
      if (newValue && this.startMarker) {
        this.findRoute(this.startMarker, newValue);
      }
    },
    endPlaces(newValue) {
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
          //{"lng": 116.360113, "lat": 39.960597},  //<!-- 足球场 -->
          //{"lng": 116.359379, "lat": 39.960564}, //节点1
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
        const center = { lng: 116.305484, lat: 39.991722 };
        const features = [
          {"icon":"cir","color":"red","name":"勺园","desc":"建筑","lnglat":{"Q":39.99172236580671,"R":116.30548421770334,"lng":116.305484,"lat":39.991722},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"北京大学东门","desc":"建筑","lnglat":{"Q":39.99210047378867,"R":116.31578390032053,"lng":116.315784,"lat":39.9921},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"yellow","name":"学一食堂","desc":"餐饮场所","lnglat":{"Q":39.98754884449269,"R":116.30809487745165,"lng":116.308095,"lat":39.987549},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"北京大学医院","desc":"建筑","lnglat":{"Q":39.99666569428598,"R":116.31416929364201,"lng":116.314169,"lat":39.996666},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"gray","name":"北京大学朗润园","desc":"其他场所","lnglat":{"Q":39.9980464982536,"R":116.3098884893954,"lng":116.309888,"lat":39.998046},"offset":{"x":-9,"y":-31},"type":"Marker"}
        ];

        map = new AMap.Map("mapContainer", {
          center: new AMap.LngLat(center.lng, center.lat),
          keyboardEnable: true,
          dragEnable: true,
          scrollWheel: true,
          doubleClickZoom: true
        });

        infoWindow = new AMap.InfoWindow({ autoMove: true, isCustom: false });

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

          // 触发事件更新导航信息
          const pathNames = order.map(idx => 
            idx === 0 ? start : points[idx].getExtData().name
          );

          this.$emit('routeDistance', {
            message: `路径: ${pathNames.join(' → ')} | 总距离: ${totalDistance.toFixed(2)}米`
          });
        };

        // 构建路径图
        this.graph = buildPathGraph();

        // 多目的地路径规划方法
        this.findRouteMultiple = (start, ends) => {

          // 检查标记点是否已加载
          if (!this.markersLoaded) {
            showDebugInfo('标记点尚未加载完成，请稍候再试');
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
          this.map.setFitView(routePolyline);
          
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
</style>
