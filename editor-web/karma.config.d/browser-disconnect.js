// CI runs the four modules' browser tests in one Gradle call, in parallel, so several headless
// Chromes share the runner. A page that is busy (wasm runs on its one thread) or starved of CPU
// can miss Karma's heartbeat: with the defaults, 5 s for a ping and 2 s to reconnect, Karma then
// fails the task with "Disconnected ... (ping timeout)" though no test failed.
config.set({
    pingTimeout: 30000,
    browserDisconnectTimeout: 30000,
});
