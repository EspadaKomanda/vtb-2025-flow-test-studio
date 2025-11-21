import { create } from 'zustand';
import { runService } from '@/lib/api';

/**
 * Store для управления прогонами тестов
 */
const useRunStore = create((set, get) => ({
  // State
  runs: {},
  currentRun: null,
  loading: false,
  error: null,

  // Actions
  startRun: async (scenarioId, mode = 'sequential', config = {}) => {
    set({ loading: true, error: null });
    try {
      const response = await runService.start({
        scenario_id: scenarioId,
        mode,
        config,
      });
      set((state) => ({
        runs: {
          ...state.runs,
          [response.data.id]: response.data,
        },
        currentRun: response.data,
        loading: false,
      }));
      return response.data;
    } catch (error) {
      set({ error: error.message, loading: false });
      throw error;
    }
  },

  fetchRunStatus: async (runId) => {
    try {
      const response = await runService.getStatus(runId);
      set((state) => ({
        runs: {
          ...state.runs,
          [runId]: response.data,
        },
        // Устанавливаем currentRun если:
        // 1. Это тот же run который уже выбран
        // 2. Или currentRun еще не установлен (null)
        currentRun:
          state.currentRun?.id === runId || !state.currentRun
            ? response.data
            : state.currentRun,
      }));
      return response.data;
    } catch (error) {
      set({ error: error.message });
      throw error;
    }
  },

  pauseRun: async (runId) => {
    try {
      const response = await runService.pause(runId);
      set((state) => ({
        runs: {
          ...state.runs,
          [runId]: response.data,
        },
        currentRun:
          state.currentRun?.id === runId
            ? response.data
            : state.currentRun,
      }));
    } catch (error) {
      set({ error: error.message });
      throw error;
    }
  },

  resumeRun: async (runId) => {
    try {
      const response = await runService.resume(runId);
      set((state) => ({
        runs: {
          ...state.runs,
          [runId]: response.data,
        },
        currentRun:
          state.currentRun?.id === runId
            ? response.data
            : state.currentRun,
      }));
    } catch (error) {
      set({ error: error.message });
      throw error;
    }
  },

  stopRun: async (runId) => {
    try {
      const response = await runService.stop(runId);
      set((state) => ({
        runs: {
          ...state.runs,
          [runId]: response.data,
        },
        currentRun:
          state.currentRun?.id === runId
            ? response.data
            : state.currentRun,
      }));
    } catch (error) {
      set({ error: error.message });
      throw error;
    }
  },

  setCurrentRun: (run) => {
    set({ currentRun: run });
  },

  updateRunProgress: (runId, progress) => {
    set((state) => {
      const run = state.runs[runId];
      if (!run) return state;

      const updatedRun = {
        ...run,
        progress,
        status: progress.percentage === 100 ? 'completed' : run.status,
      };

      return {
        runs: {
          ...state.runs,
          [runId]: updatedRun,
        },
        currentRun:
          state.currentRun?.id === runId
            ? updatedRun
            : state.currentRun,
      };
    });
  },

  clearError: () => {
    set({ error: null });
  },
}));

export default useRunStore;
