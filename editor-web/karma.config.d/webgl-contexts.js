// Every mounted editor takes a WebGL context that Compose Multiplatform 1.12 does not give back
// on dispose (W-1), so a suite that mounts many editors sits at headless Chrome's limit of active
// contexts, and whether a late mount still gets one depends on when the garbage collector happens
// to run. A higher limit keeps the browser tests independent of that.
//
// CI runners have no GPU, so WebGL there comes from SwiftShader, Chrome's software renderer.
// From Chrome 159, headless Chrome on Linux no longer falls back to it unless asked: without the
// opt-in there is no WebGL context, Skiko never draws, and every test that waits for a frame times
// out. The pages here are our own tests, not untrusted content, which is what the flag's "unsafe"
// is about. On a machine with a GPU it changes nothing.
config.set({
    browsers: ['ChromeHeadlessManyWebGL'],
    customLaunchers: {
        ChromeHeadlessManyWebGL: {
            base: 'ChromeHeadless',
            flags: ['--max-active-webgl-contexts=64', '--enable-unsafe-swiftshader'],
        },
    },
});
