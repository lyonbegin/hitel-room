FROM oven/bun:1-alpine
WORKDIR /app
COPY package.json *.ts ./
COPY admin ./admin
USER bun
ENV NODE_ENV=production
CMD ["bun","index.ts"]
