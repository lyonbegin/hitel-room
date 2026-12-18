import {copyFileSync} from "node:fs";
copyFileSync("node_modules/@rive-app/canvas/rive.js","public/v5/rive.js");
import type {NextConfig} from "next";
const config:NextConfig={output:"export",basePath:"/hitel-room/education/ssam-demo",trailingSlash:true,images:{unoptimized:true},devIndicators:false,poweredByHeader:false};
export default config;

