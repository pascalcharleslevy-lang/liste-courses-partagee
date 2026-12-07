FROM node:22-slim
WORKDIR /app
COPY listup-mcp.mjs .
ENV PORT=7860
EXPOSE 7860
USER node
CMD ["node", "listup-mcp.mjs"]
