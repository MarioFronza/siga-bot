const { Compilation, WebpackError } = require("webpack");

const FORWARDER = /\(\.\.\.(\w+)\)\s*=>\s*\((\w+)\s*=\s*(loadedWasm\._(?:\.\w+|\["\w+"\]))\)\(\.\.\.\1\)/g;
const MINIFIED_FORWARDER = /\(\.\.\.(\w+)\)=>\(\w+=\w+\._\.\w+\)\(\.\.\.\1\)/g;

class SkikoTailCalls {
    apply(compiler) {
        compiler.hooks.thisCompilation.tap("SkikoTailCalls", (compilation) => {
            const { RawSource } = compiler.webpack.sources;
            const scripts = () => Object.keys(compilation.assets).filter((name) => /\.m?js$/.test(name));
            compilation.hooks.processAssets.tap({ name: "SkikoTailCalls", stage: Compilation.PROCESS_ASSETS_STAGE_OPTIMIZE }, () => {
                for (const name of scripts()) {
                    const source = compilation.assets[name].source().toString();
                    const rewritten = source.replace(FORWARDER, "(...$1) => { try { return ($2 = $3)(...$1) } finally {} }");
                    if (rewritten !== source) compilation.updateAsset(name, new RawSource(rewritten));
                }
            });
            compilation.hooks.processAssets.tap({ name: "SkikoTailCalls", stage: Compilation.PROCESS_ASSETS_STAGE_ANALYSE }, () => {
                for (const name of scripts()) {
                    const left = (compilation.assets[name].source().toString().match(MINIFIED_FORWARDER) || []).length;
                    if (left > 0) compilation.errors.push(new WebpackError(`${name} keeps ${left} Skiko tail calls that Safari 27.2 breaks`));
                }
            });
        });
    }
}

config.plugins.push(new SkikoTailCalls());
