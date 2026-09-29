export class TelemetryService {
    private static instance: TelemetryService;
    private offlineQueue: any[] = [];
    private dbName = "VerbumTelemetryDB";
    private readonly ENDPOINT = "/api/telemetry/report";

    private constructor() {
        this.initLocalStore();
        this.setupGlobalErrorHandlers();
        // Sincronização periódica quando online
        setInterval(() => this.syncTelemetry(), 60000);
        window.addEventListener('online', () => this.syncTelemetry());
    }

    public static getInstance(): TelemetryService {
        if (!TelemetryService.instance) {
            TelemetryService.instance = new TelemetryService();
        }
        return TelemetryService.instance;
    }

    private initLocalStore() {
        const req = indexedDB.open(this.dbName, 1);
        req.onupgradeneeded = (e: any) => {
            const db = e.target.result;
            if (!db.objectStoreNames.contains("logs")) {
                db.createObjectStore("logs", { autoIncrement: true });
            }
        };
    }

    private setupGlobalErrorHandlers() {
        window.onerror = (message, source, lineno, colno, error) => {
            this.logEvent("APP_CRASH", { message, source, lineno, error: error?.stack });
            return false;
        };

        window.addEventListener("unhandledrejection", (event) => {
            this.logEvent("UNHANDLED_PROMISE", { reason: event.reason });
        });
    }

    public logEvent(eventName: string, data: any = {}) {
        const payload = {
            event: eventName,
            data,
            timestamp: new Date().toISOString(),
            userAgent: navigator.userAgent
        };
        
        console.log(`[Telemetry] ${eventName}`, payload);

        if (navigator.onLine) {
            this.sendToBackend(payload).catch(() => this.saveLocally(payload));
        } else {
            this.saveLocally(payload);
        }
    }

    private saveLocally(payload: any) {
        const req = indexedDB.open(this.dbName, 1);
        req.onsuccess = (e: any) => {
            const db = e.target.result;
            const tx = db.transaction("logs", "readwrite");
            tx.objectStore("logs").add(payload);
        };
    }

    private async syncTelemetry() {
        if (!navigator.onLine) return;

        const req = indexedDB.open(this.dbName, 1);
        req.onsuccess = (e: any) => {
            const db = e.target.result;
            const tx = db.transaction("logs", "readonly");
            const store = tx.objectStore("logs");
            const request = store.getAll();

            request.onsuccess = async () => {
                const logs = request.result;
                if (logs.length > 0) {
                    try {
                        await this.sendToBackend({ batch: logs });
                        // Clear store if successful
                        const clearTx = db.transaction("logs", "readwrite");
                        clearTx.objectStore("logs").clear();
                    } catch (err) {
                        console.warn("[Telemetry] Sync failed. Will retry later.");
                    }
                }
            };
        };
    }

    private async sendToBackend(payload: any) {
        // Envio anônimo (Sem cookies ou credenciais pessoais na telemetria ética)
        return fetch(this.ENDPOINT, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
    }

    public trackPerformance(metricName: string, valueMs: number) {
        this.logEvent("PERFORMANCE", { metric: metricName, ms: valueMs });
    }
}
