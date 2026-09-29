const CACHE_NAME = 'verbum-v8-production';
const STATIC_ASSETS = [
    '/',
    '/index.html',
    '/css/main.css',
    '/js/dist/index.js',
    '/js/dist/ai.worker.js',
    '/manifest.json'
];

self.addEventListener('install', (e) => {
    e.waitUntil(
        caches.open(CACHE_NAME).then((cache) => {
            return cache.addAll(STATIC_ASSETS);
        })
    );
    self.skipWaiting();
});

self.addEventListener('activate', (e) => {
    e.waitUntil(
        caches.keys().then((cacheNames) => {
            return Promise.all(
                cacheNames.map((cache) => {
                    if (cache !== CACHE_NAME && cache !== 'verbum-api-cache' && cache !== 'verbum-wasm-cache') {
                        return caches.delete(cache);
                    }
                })
            );
        })
    );
    self.clients.claim();
});

self.addEventListener('fetch', (e) => {
    const url = new URL(e.request.url);

    // Network-First para a API REST
    if (url.pathname.startsWith('/api/')) {
        e.respondWith(
            fetch(e.request)
                .then((response) => {
                    return caches.open('verbum-api-cache').then((cache) => {
                        cache.put(e.request, response.clone());
                        return response;
                    });
                })
                .catch(() => caches.match(e.request))
        );
        return;
    }

    // Cache especial para arquivos de IA On-Device (WASM/ONNX/Pesos Llama)
    if (url.pathname.match(/\.(wasm|onnx|bin|json)$/) || url.pathname.includes('mlc-chat-config')) {
        e.respondWith(
            caches.match(e.request).then((cachedResponse) => {
                if (cachedResponse) return cachedResponse;
                return fetch(e.request).then((networkResponse) => {
                    return caches.open('verbum-wasm-cache').then((cache) => {
                        cache.put(e.request, networkResponse.clone());
                        return networkResponse;
                    });
                });
            })
        );
        return;
    }

    // Cache-First para Assets Estáticos (CSS, Fontes, JS)
    e.respondWith(
        caches.match(e.request).then((cachedResponse) => {
            if (cachedResponse) return cachedResponse;
            return fetch(e.request).then((networkResponse) => {
                return caches.open(CACHE_NAME).then((cache) => {
                    cache.put(e.request, networkResponse.clone());
                    return networkResponse;
                });
            });
        })
    );
});
