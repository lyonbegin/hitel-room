FROM oven/bun:1-alpine
WORKDIR /app
# 책 표지: PDF 첫 페이지를 그림으로 바꾸는 pdftoppm
RUN apk add --no-cache poppler-utils poppler-data
COPY package.json base.json *.ts ./
COPY admin ./admin
COPY bulk ./bulk
COPY village ./village
USER bun
ENV NODE_ENV=production
CMD ["bun","index.ts"]
