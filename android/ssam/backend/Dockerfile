FROM oven/bun:1-alpine
WORKDIR /app
COPY package.json base.json *.ts ./
COPY admin ./admin
COPY bulk ./bulk
USER bun
ENV NODE_ENV=production
CMD ["bun","index.ts"]
