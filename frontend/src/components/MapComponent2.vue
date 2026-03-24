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
  mounted() {
    this.loadMap();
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
      let markersLoaded = false;

      showDebugInfo('开始加载地图...');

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
        showDebugInfo('高德地图API加载成功，正在初始化地图...');

        const center = {lng: 116.317159, lat: 39.993166};
        const features = [{"icon":"cir","color":"blue","name":"清华大学紫荆操场","desc":"运动场所","lnglat":{"Q":40.009512756640916,"R":116.32932852879168,"lng":116.329329,"lat":40.009513},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"yellow","name":"玉树园餐厅","desc":"餐饮场所","lnglat":{"Q":40.01185473820128,"R":116.33217167034746,"lng":116.332172,"lat":40.011855},"offset":{"x":-9,"y":-31},"type":"Marker"}, {"icon":"cir","color":"red","name":"清华大学医院","desc":"建筑","lnglat":{"Q":40.00280685232996,"R":116.31814907759428,"lng":116.318149,"lat":40.002807},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"图书馆","desc":"建筑","lnglat":{"Q":40.004771815114,"R":116.32333513811227,"lng":116.323335,"lat":40.004772},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"清华大学法学楼","desc":"建筑","lnglat":{"Q":39.998064861552734,"R":116.33212077945473,"lng":116.332121,"lat":39.998065},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"启迪科技大厦","desc":"建筑","lnglat":{"Q":39.99358673741505,"R":116.33086796924471,"lng":116.330868,"lat":39.993587},"offset":{"x":-9,"y":-31},"type":"Marker"},
          {"icon":"cir","color":"red","name":"清华大学物理学院","desc":"建筑","lnglat":{"Q":39.99316649687527,"R":116.31715918958184,"lng":116.317159,"lat":39.993166},"offset":{"x":-9,"y":-31},"type":"Marker"}];

        const map = new AMap.Map("mapContainer", {
          center: new AMap.LngLat(center.lng, center.lat),
          keyboardEnable: true,
          dragEnable: true,
          scrollWheel: true,
          doubleClickZoom: true
        });

        map.on('error', function(e) {
          //showDebugInfo('地图加载错误: ' + JSON.stringify(e));
        });

        map.on('complete', function() {
          showDebugInfo('地图初始化完成，正在加载地图要素...');
          loadFeatures();

          setTimeout(() => {
            if (markersLoaded) {
              adjustMapView();
              //showDebugInfo('延迟调整地图视野成功');
            } else {
              //showDebugInfo('标记尚未加载完成，视野调整延迟');
              setTimeout(adjustMapView, 1000);
            }
          }, 500);
        });

        window.addEventListener('resize', () => {
          if (markersLoaded) {
            adjustMapView();
            //showDebugInfo('窗口大小变化，重新调整地图视野');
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

                  allMarkers.push(feature);
                  //showDebugInfo(`添加标记: ${data.name} (${data.type})，位置: ${data.lnglat.lng}, ${data.lnglat.lat}`);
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
                  //showDebugInfo(`添加折线: ${data.name} (${data.type})`);
                  break;
                default:
                  feature = null;
                  //showDebugInfo(`未知要素类型: ${data.type}`);
              }
              if (feature) {
                feature.on('click', mapFeatureClick);
                //showDebugInfo(`成功添加事件监听: ${data.name}`);
              }
            } catch (error) {
              //showDebugInfo(`添加要素 ${data.name} 失败: ${error.message}`);
            }
          }

          markersLoaded = true;
          //showDebugInfo(`地图要素加载完成，共加载 ${i} 个要素`);
          adjustMapView();
        };

        const adjustMapView = () => {
          if (!markersLoaded || allMarkers.length === 0) {
            showDebugInfo('无法调整视野：标记未加载或没有标记');
            return;
          }

          try {
            map.setFitView(allMarkers, false, [80, 80, 80, 80]);

            const bounds = map.getBounds();
            const zoom = map.getZoom();
            //showDebugInfo(`地图视野调整成功，当前缩放级别: ${zoom}`);
            //showDebugInfo(`视野范围: 西南角(${bounds.getSouthWest().getLng()}, ${bounds.getSouthWest().getLat()}), 东北角(${bounds.getNorthEast().getLng()}, ${bounds.getNorthEast().getLat()})`);

            const lngRange = bounds.getNorthEast().getLng() - bounds.getSouthWest().getLng();
            const latRange = bounds.getNorthEast().getLat() - bounds.getSouthWest().getLat();

            if (lngRange < 0.001 && latRange < 0.001) {
              //showDebugInfo('警告: 标记点分布过于集中，视野范围可能受限');
              if (zoom < 16) {
                map.setZoom(16);
                //showDebugInfo(`强制设置缩放级别为16，以确保标记可见`);
              }
            }
          } catch (error) {
            //showDebugInfo(`调整视野失败: ${error.message}`);
            map.setZoom(15);
            //showDebugInfo(`使用备选方案: 设置缩放级别为15`);
          }
        };

        const mapFeatureClick = (e) => {
          let infoWindow;
          if (!infoWindow) {
            infoWindow = new AMap.InfoWindow({ autoMove: true, isCustom: false });
          }
          const extData = e.target.getExtData();
          infoWindow.setContent("<div class='myinfowindow'><h5>" + extData.name + "</h5><div>" + extData.desc + "</div></div>");
          infoWindow.open(map, e.lnglat);
        };
      })
      .catch((e) => {
        console.error(e);
      });
    }
  }
}
</script>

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