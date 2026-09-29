/**
 * VERBUM — Router
 * Tab navigation lifecycle management and view isolation.
 */
import { bus } from '../state/EventBus';

export interface ViewModule {
  mount: () => void;
  unmount: () => void;
}

export class Router {
  private static instance: Router;
  private currentTabId: string = 'view-study';
  private modules: Map<string, ViewModule> = new Map();

  private constructor() {}

  public static getInstance(): Router {
    if (!Router.instance) {
      Router.instance = new Router();
    }
    return Router.instance;
  }

  public registerModule(tabId: string, module: ViewModule) {
    this.modules.set(tabId, module);
    // If the module being registered is the current tab, mount it immediately
    if (this.currentTabId === tabId) {
      module.mount();
    }
  }

  public switchTab(tabId: string) {
    if (this.currentTabId === tabId) return;

    // Unmount current
    if (this.modules.has(this.currentTabId)) {
      this.modules.get(this.currentTabId)!.unmount();
    }

    // Update DOM visibility
    document.querySelectorAll('.tab-view').forEach(el => {
      el.classList.remove('active');
      (el as HTMLElement).style.display = 'none';
    });

    const targetView = document.getElementById(tabId);
    if (targetView) {
      targetView.classList.add('active');
      targetView.style.display = 'block';
    }

    // Mount new
    if (this.modules.has(tabId)) {
      this.modules.get(tabId)!.mount();
    }

    this.currentTabId = tabId;
    bus.emit('navigation:tab-changed', tabId);
  }

  public getCurrentTab(): string {
    return this.currentTabId;
  }
}

export const router = Router.getInstance();
