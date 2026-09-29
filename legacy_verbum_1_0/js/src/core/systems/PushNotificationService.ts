export class PushNotificationService {
    public async requestPermission(): Promise<boolean> {
        if (!('Notification' in window)) {
            console.warn('Este browser não suporta notificações de desktop');
            return false;
        }

        const permission = await Notification.requestPermission();
        return permission === 'granted';
    }

    public scheduleMorningMana() {
        // Logica para agendar localmente a notificação diária
        // Na prática de um PWA, isso usa a Push API conectada ao Service Worker
        console.log("Agendando Maná Matinal (Notificação) para as 07:00...");
    }

    public scheduleStreakWarning() {
        console.log("Agendando Alerta de Ofensiva (Notificação) para as 20:00 se inativo...");
    }

    public triggerLocalNotification(title: string, body: string, iconUrl?: string) {
        if (Notification.permission === 'granted') {
            navigator.serviceWorker.ready.then(registration => {
                registration.showNotification(title, {
                    body: body,
                    icon: iconUrl || '/icons/icon-192x192.png',
                    vibrate: [200, 100, 200],
                    badge: '/icons/badge.png'
                });
            });
        }
    }
}
