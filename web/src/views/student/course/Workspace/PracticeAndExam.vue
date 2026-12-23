<template>
  <div class="dashboard-container">
    <!-- 1. 顶部面包屑/返回导航 (仅在进入子功能时显示) -->
    <div v-if="activeTab !== 'menu'" class="sub-header">
      <button class="back-btn" @click="backToMenu">
        <svg class="svg" viewBox="0 0 24 24" fill="none" stroke="currentColor">
          <path d="M19 12H5M12 19l-7-7 7-7" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
        返回测评大厅
      </button>
      <span class="view-title">{{ activeModuleInfo?.name }}</span>
    </div>

    <!-- 2. 大厅卡片区 (仅在 activeTab 为 'menu' 时显示) -->
    <div v-if="activeTab === 'menu'" class="menu-view">
      <header class="dashboard-header">
        <h1>学习测评中心</h1>
        <p>请选择您要进入的学习版块</p>
      </header>

      <div class="card-grid">
        <div
            class="parent"
            v-for="item in modules"
            :key="item.id"
            @click="changeView(item.id)"
        >
          <div class="card" :style="{ background: item.bgGradient }">
            <div class="glass"></div>
            <div class="logo">
              <span class="circle circle1"></span>
              <span class="circle circle2"></span>
              <span class="circle circle3"></span>
              <span class="circle circle4"></span>
              <span class="circle circle5">
                <svg class="svg" viewBox="0 0 24 24" stroke="currentColor" fill="none">
                  <path :d="item.iconPath" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
                </svg>
              </span>
            </div>
            <div class="content">
              <span class="title">{{ item.name }}</span>
              <span class="text">{{ item.desc }}</span>
            </div>
            <div class="bottom">
              <div class="social-buttons-container">
                <button class="social-button" @click.stop="changeView(item.id)">
                  <svg class="svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
                    <path d="M5 12h14M12 5l7 7-7 7" stroke-linecap="round" stroke-linejoin="round"/>
                  </svg>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 3. 功能组件呈现区 (动态加载对应组件) -->
    <div v-else class="component-renderer">
      <transition name="fade-transform" mode="out-in">
        <component :is="activeComponent" />
      </transition>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, markRaw } from 'vue';

// 导入组件（去掉 ErrorsView）
import PracticeView from '@/views/student/course/Workspace/PracticeAndExam/practice.vue';
import BankView from '@/views/student/course/Workspace/PracticeAndExam/bank.vue';
import ExamView from '@/views/student/course/Workspace/PracticeAndExam/exam.vue';

const activeTab = ref('menu');

const modules = [
  {
    id: 'practice',
    name: '练习',
    component: markRaw(PracticeView),
    desc: '巩固核心知识漏洞点，随时切磋，提高刷题手感。',
    bgGradient: 'linear-gradient(135deg, #0ba360 0%, #3cba92 100%)',
    iconPath: 'M12 20h9M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z',
  },
  {
    id: 'bank',
    name: '综合题库',
    component: markRaw(BankView),
    desc: '分类检索多维筛选，海量题目自由选用与重点突破。',
    bgGradient: 'linear-gradient(135deg, #00c6ff 0%, #0072ff 100%)',
    iconPath: 'M4 6h16M4 10h16M4 14h16M4 18h16',
  },
  {
    id: 'exam',
    name: '模拟考试',
    component: markRaw(ExamView),
    desc: '拟真模考考试，倒计时自动交卷，综合检验当前水平。',
    bgGradient: 'linear-gradient(135deg, #f12711 0%, #f5af19 100%)',
    iconPath: 'M12 8v4l3 3m6-3a9 9 0 1 1-18 0 9 9 0 0 1 18 0z',
  }
];

// 计算属性：当前要显示的组件
const activeComponent = computed(() => {
  const mod = modules.find(m => m.id === activeTab.value);
  return mod ? mod.component : null;
});

// 计算属性：获取当前模块信息
const activeModuleInfo = computed(() => {
  return modules.find(m => m.id === activeTab.value);
});

// 切换视图
const changeView = (id) => {
  activeTab.value = id;
};

// 返回大厅
const backToMenu = () => {
  activeTab.value = 'menu';
};
</script>

<style scoped>
/* 容器基础样式 */
.dashboard-container {
  width: 100%;
  height: 100%;
  box-sizing: border-box;
  padding: 20px;
  background-color: #ffffff;
  overflow-y: auto;
}

/* 子页面头部导航 */
.sub-header {
  display: flex;
  align-items: center;
  margin-bottom: 25px;
  padding-bottom: 15px;
  border-bottom: 1px solid #f3f4f6;
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #f3f4f6;
  border: none;
  padding: 8px 16px;
  border-radius: 10px;
  cursor: pointer;
  font-weight: 600;
  color: #4b5563;
  transition: all 0.2s;
}

.back-btn:hover {
  background: #e5e7eb;
  color: #111827;
}

.back-btn .svg {
  width: 16px;
  height: 16px;
}

.view-title {
  font-size: 1.2rem;
  font-weight: 700;
  color: #111827;
}

/* 标题样式 */
.dashboard-header {
  text-align: center;
  margin-bottom: 40px;
}
.dashboard-header h1 {
  font-size: 2.2rem;
  font-weight: 800;
  color: #1f2937;
  margin-bottom: 8px;
}
.dashboard-header p {
  color: #6b7280;
  font-size: 1rem;
}

/* 内容渲染区动画 */
.component-renderer {
  width: 100%;
  animation: slideUp 0.4s ease-out;
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

/* --- 下面是你提供的卡片原有 3D 样式 (保持不变) --- */
.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 25px;
  width: 100%;
}

.parent {
  width: 100%;
  height: 320px;
  perspective: 1000px;
  cursor: pointer;
}

.card {
  width: 100%; height: 100%;
  border-radius: 30px;
  transition: all 0.5s ease-in-out;
  transform-style: preserve-3d;
  box-shadow: rgba(0, 0, 0, 0.1) 0px 20px 25px -5px;
  position: relative;
}

.glass {
  position: absolute; inset: 8px;
  border-radius: 25px; border-top-right-radius: 100%;
  background: linear-gradient(0deg, rgba(255, 255, 255, 0.2) 0%, rgba(255, 255, 255, 0.5) 100%);
  backdrop-filter: blur(5px);
  transform: translate3d(0px, 0px, 25px);
  border-left: 1px solid rgba(255, 255, 255, 0.5);
  transition: all 0.5s ease-in-out;
}

.content {
  padding: 100px 30px 0px 30px;
  transform: translate3d(0, 0, 26px);
  position: relative; z-index: 10;
}

.content .title { display: block; color: #fff; font-weight: 900; font-size: 22px; }
.content .text { display: block; color: rgba(255, 255, 255, 0.95); font-size: 14px; margin-top: 15px; line-height: 1.5; }

.bottom {
  position: absolute; bottom: 20px; left: 20px; right: 20px;
  display: flex; justify-content: flex-end;
  transform: translate3d(0, 0, 26px);
}

.social-button {
  width: 38px; aspect-ratio: 1;
  background: white; border-radius: 50%; border: none;
  display: grid; place-content: center;
  cursor: pointer; transition: all 0.2s;
}

.social-button .svg { width: 18px; stroke: #333; }
.social-button:hover { background: black; transform: scale(1.1); }
.social-button:hover .svg { stroke: white; }

.logo { position: absolute; right: 0; top: 0; transform-style: preserve-3d; }
.logo .circle { position: absolute; border-radius: 50%; background: rgba(255, 255, 255, 0.2); transition: all 0.5s; }
.logo .circle1 { width: 170px; top: 8px; right: 8px; transform: translate3d(0, 0, 20px); }
.logo .circle5 { width: 50px; top: 30px; right: 30px; display: grid; place-content: center; transform: translate3d(0, 0, 100px); }
.logo .circle5 .svg { width: 20px; stroke: white; }

.parent:hover .card { transform: rotate3d(1, 1, 0, 20deg); }
</style>