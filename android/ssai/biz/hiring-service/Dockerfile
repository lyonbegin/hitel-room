FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY server.py .
RUN useradd --system --uid 10001 ssai && mkdir /data && chown ssai /data
USER ssai
ENV PORT=8080
ENV DB_PATH=/data/hiring.sqlite
EXPOSE 8080
CMD ["python","server.py"]
