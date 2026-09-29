/**
 * VERBUM — EventBus
 * Hermetic Pub/Sub system for cross-domain communication.
 */

type EventHandler = (payload?: any) => void;

export class EventBus {
  private static instance: EventBus;
  private listeners: Map<string, EventHandler[]> = new Map();

  private constructor() {}

  public static getInstance(): EventBus {
    if (!EventBus.instance) {
      EventBus.instance = new EventBus();
    }
    return EventBus.instance;
  }

  public on(event: string, callback: EventHandler): void {
    if (!this.listeners.has(event)) {
      this.listeners.set(event, []);
    }
    this.listeners.get(event)!.push(callback);
  }

  public off(event: string, callback: EventHandler): void {
    if (!this.listeners.has(event)) return;
    const callbacks = this.listeners.get(event)!;
    const index = callbacks.indexOf(callback);
    if (index !== -1) {
      callbacks.splice(index, 1);
    }
  }

  public emit(event: string, payload?: any): void {
    if (!this.listeners.has(event)) return;
    const callbacks = this.listeners.get(event)!;
    callbacks.forEach(callback => {
      try {
        callback(payload);
      } catch (e) {
        console.error(`[EventBus] Error in listener for event ${event}:`, e);
      }
    });
  }
}

// Singleton export
export const bus = EventBus.getInstance();
