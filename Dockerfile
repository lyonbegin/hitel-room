FROM oven/bun:1.3-slim
WORKDIR /lab
COPY package.json bun.lock ./
RUN bun install --frozen-lockfile
COPY build.ts server.ts prompts.json ./
COPY src src
COPY public/index.html public/index.html
RUN bun build.ts && chown -R bun /lab
USER bun
CMD ["bun","server.ts"]
