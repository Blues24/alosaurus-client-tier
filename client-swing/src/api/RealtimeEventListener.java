package api;

public interface RealtimeEventListener {
    void onRealtimeEvent(String eventName, String rawJsonMessage);
}
