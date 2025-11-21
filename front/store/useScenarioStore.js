import { create } from 'zustand';
import { scenariosService } from '@/lib/api';

/**
 * Store для управления сценариями
 */
const useScenarioStore = create((set, get) => ({
  // State
  scenarios: [],
  currentScenario: null,
  loading: false,
  error: null,

  // Actions
  fetchScenarios: async (projectId = null) => {
    set({ loading: true, error: null });
    try {
      const response = await scenariosService.getAll(projectId);
      set({ scenarios: response.data, loading: false });
    } catch (error) {
      set({ error: error.message, loading: false });
    }
  },

  fetchScenarioById: async (id) => {
    set({ loading: true, error: null });
    try {
      const response = await scenariosService.getById(id);
      set({ currentScenario: response.data, loading: false });
    } catch (error) {
      set({ error: error.message, loading: false });
    }
  },

  createScenario: async (data) => {
    set({ loading: true, error: null });
    try {
      const response = await scenariosService.create(data);
      set((state) => ({
        scenarios: [...state.scenarios, response.data],
        loading: false,
      }));
      return response.data;
    } catch (error) {
      set({ error: error.message, loading: false });
      throw error;
    }
  },

  updateScenario: async (id, data) => {
    set({ loading: true, error: null });
    try {
      const response = await scenariosService.update(id, data);
      set((state) => ({
        scenarios: state.scenarios.map((s) =>
          s.id === id ? response.data : s
        ),
        currentScenario:
          state.currentScenario?.id === id
            ? response.data
            : state.currentScenario,
        loading: false,
      }));
      return response.data;
    } catch (error) {
      set({ error: error.message, loading: false });
      throw error;
    }
  },

  deleteScenario: async (id) => {
    set({ loading: true, error: null });
    try {
      await scenariosService.delete(id);
      set((state) => ({
        scenarios: state.scenarios.filter((s) => s.id !== id),
        currentScenario:
          state.currentScenario?.id === id ? null : state.currentScenario,
        loading: false,
      }));
    } catch (error) {
      set({ error: error.message, loading: false });
      throw error;
    }
  },

  setCurrentScenario: (scenario) => {
    set({ currentScenario: scenario });
  },

  updateBlocks: (blocks) => {
    set((state) => ({
      currentScenario: {
        ...state.currentScenario,
        flow_config: {
          ...state.currentScenario?.flow_config,
          blocks,
        },
      },
    }));
  },

  clearError: () => {
    set({ error: null });
  },
}));

export default useScenarioStore;
