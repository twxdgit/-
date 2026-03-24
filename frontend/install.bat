@echo off
echo Installing dependencies...
npm install

echo Installing development dependencies...
npm install -D @types/node @vitejs/plugin-vue typescript vite vue-tsc

echo Installing Vue and related packages...
npm install vue@latest vue-router@4 pinia@2

echo Installing UI components...
npm install element-plus @element-plus/icons-vue

echo Installing utilities...
npm install axios lodash

echo Done! 