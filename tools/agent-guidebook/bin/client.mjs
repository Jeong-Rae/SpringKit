import { createConnection } from "node:net";
import { readFileSync } from "node:fs";

if (process.argv.length === 2) process.exit(0);

const socket = createConnection(process.argv[2], { allowHalfOpen: true });
const chunks = [];
socket.on("connect", () => socket.end(readFileSync(0)));
socket.on("data", chunk => chunks.push(chunk));
socket.on("error", error => {
  console.error(error.message);
  process.exitCode = 1;
});
socket.on("end", () => {
  const response = Buffer.concat(chunks);
  if (response.length < 5 || response.readUInt32BE(1) !== response.length - 5) {
    console.error("Guidebook 응답 길이가 올바르지 않습니다.");
    process.exitCode = 1;
    return;
  }
  process.exitCode = response[0];
  const output = response[0] === 0 ? process.stdout : process.stderr;
  output.write(response.subarray(5));
});
