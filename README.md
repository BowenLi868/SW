# Silky Whisper Shop

**High-SEO, legally compliant e-commerce platform for adult toys/lingerie in Ontario, Canada**

## Quick Start

1. **Read CLAUDE.md first** - Contains essential rules for Claude Code
2. Follow the pre-task compliance checklist before starting any work
3. Use proper module structure under `src/main/java/`
4. Commit after every completed task

## Project Goals

🎯 **Core Requirements:**
- **SEO Excellence** (Score >90): Keyword strategy, AMP, schema markup
- **Modern UI/UX**: Soft pastel palette with cute design elements
- **Java Backend**: Spring Boot 3 + Spring Security + PostgreSQL
- **Legal Compliance**: PIPEDA, age verification, Ontario regulations

🚀 **Key Features:**
- Discreet packaging and billing
- Multi-language support (EN/FR/中文)
- Payment integration (Stripe/PayPal/Interac)
- Admin dashboard with drag-and-drop tools
- Smart mega menu with AI-powered search

## Project Structure

**Backend (Java):**
```
src/main/java/com/silkywhisper/
├── core/         # Core business logic
├── api/          # REST/GraphQL endpoints
├── services/     # Service layer
├── models/       # Data models
├── compliance/   # Legal & regulatory
├── seo/          # SEO optimization
├── admin/        # Admin dashboard
└── frontend/     # React.js integration
```

**Key Modules:**
- **E-Commerce Engine**: Product catalog, cart, checkout
- **SEO System**: Content hub, keyword optimization
- **Compliance Engine**: Age verification, privacy policies
- **Payment Gateway**: Multi-provider integration
- **Admin Tools**: Menu manager, promo engine

## Development Guidelines

- **Always search first** before creating new files
- **Extend existing** functionality rather than duplicating  
- **Use Task agents** for operations >30 seconds
- **Single source of truth** for all functionality
- **Java enterprise patterns** - Spring Boot best practices
- **Scalable architecture** - microservices ready
- **Security first** - OWASP compliance

## Technical Stack

**Backend:**
- Java 17+ with Spring Boot 3
- Spring Security for authentication
- PostgreSQL database
- Maven build system

**Frontend:**
- React.js with modern hooks
- Responsive design (mobile-first)
- AMP for SEO optimization

**Infrastructure:**
- Docker containerization
- CI/CD pipeline ready
- Cloud deployment ready

## Legal & Compliance

**Ontario Requirements:**
- PIPEDA privacy compliance
- Age verification (18+)
- Bilingual content (EN/FR)
- Discreet shipping restrictions

**Security:**
- PCI-DSS Level 1 compliance
- Encrypted payment processing
- Secure session management
- Data protection protocols
