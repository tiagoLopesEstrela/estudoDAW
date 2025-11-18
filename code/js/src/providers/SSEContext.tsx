import React, { createContext, useCallback, useContext, useRef, useState } from 'react';

interface BaseEvent {
    type: string;
    [key: string]: any;
}

type EventHandler = (data: any) => void;

interface SSEEmitterContextType {
    connectSSE: () => Promise<void>;
    disconnectSSE: () => void;
    isSSEConnected: boolean;
    registerHandler: (eventType: string, handler: EventHandler) => void;
    unregisterHandler: (eventType: string) => void;
}

const SSEEmitterContext = createContext<SSEEmitterContextType | undefined>(undefined);

export function SSEEmitterProvider({ children }: { children: React.ReactNode }) {
    const emitterRef = useRef<EventSource | null>(null);
    const [isSSEConnected, setIsConnected] = useState(false);

    const handlers = useRef(new Map<string, EventHandler>());

    const handleMessage = (event: MessageEvent) => {
        try {
            const data: BaseEvent = JSON.parse(event.data);

            const handler = handlers.current.get(data.type);

            if (handler) {
                handler(data);
            }

        } catch (e) {
            console.error('Raw SSE data error:', event.data, e);
        }
    };

    const registerHandler = useCallback((eventType: string, handler: EventHandler) => {
        handlers.current.set(eventType, handler);
    }, []);

    const unregisterHandler = useCallback((eventType: string) => {
        handlers.current.delete(eventType);
    }, []);

    const connectSSE = useCallback(() => {
        return new Promise<void>((resolve) => {
            if (!emitterRef.current) {
                const token = localStorage.getItem('authToken');

                const sseUrl = token
                    ? `/api/users/listen?token=${encodeURIComponent(token)}`
                    : '/api/users/listen';

                emitterRef.current = new EventSource(sseUrl, {
                    withCredentials: true
                });

                emitterRef.current.onopen = () => {
                    setIsConnected(true);
                    resolve();
                };

                emitterRef.current.onerror = () => {
                    setIsConnected(false);
                    resolve();
                };

                emitterRef.current.addEventListener('message', handleMessage);
            } else {
                resolve();
            }
        });
    }, []);

    const disconnectSSE = useCallback(() => {
        if (emitterRef.current) {
            emitterRef.current.removeEventListener('message', handleMessage);
            emitterRef.current.close();
            emitterRef.current = null;
            setIsConnected(false);
            handlers.current.clear();
        }
    }, []);

    return (
        <SSEEmitterContext.Provider value={{
            connectSSE,
            disconnectSSE,
            isSSEConnected,
            registerHandler,
            unregisterHandler
        }}>
            {children}
        </SSEEmitterContext.Provider>
    );
}

export function useSSEEmitter() {
    const context = useContext(SSEEmitterContext);
    if (context === undefined) {
        throw new Error('useSSEEmitter must be used within a SSEEmitterProvider');
    }
    return context;
}