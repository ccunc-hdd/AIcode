FROM node:20-slim

WORKDIR /app

# Install dependencies needed for some node modules if any (though currently mostly JS)
# RUN apt-get update && apt-get install -y python3 make g++ && rm -rf /var/lib/apt/lists/*

COPY package*.json ./
RUN npm install --production

COPY . .

# Create workspace directory
RUN mkdir -p workspace

EXPOSE 3000

ENV NODE_ENV=production
ENV PORT=3000
ENV BUILD_SECRET_TOKEN=HC_LOWCODE_SECURE_TOKEN_2026

CMD ["node", "server.js"]
