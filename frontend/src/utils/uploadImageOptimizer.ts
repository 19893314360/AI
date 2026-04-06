type ImageOptimizationRule = {
  maxWidth: number;
  maxHeight: number;
  quality: number;
  skipUnderBytes: number;
  thumbnailMaxWidth: number;
  thumbnailMaxHeight: number;
  thumbnailQuality: number;
};

const DEFAULT_RULE: ImageOptimizationRule = {
  maxWidth: 1800,
  maxHeight: 1800,
  quality: 0.82,
  skipUnderBytes: 256 * 1024,
  thumbnailMaxWidth: 720,
  thumbnailMaxHeight: 720,
  thumbnailQuality: 0.76,
};

const IMAGE_RULES: Record<string, ImageOptimizationRule> = {
  room: {
    maxWidth: 1920,
    maxHeight: 1440,
    quality: 0.82,
    skipUnderBytes: 300 * 1024,
    thumbnailMaxWidth: 720,
    thumbnailMaxHeight: 540,
    thumbnailQuality: 0.74,
  },
  meter: {
    maxWidth: 1600,
    maxHeight: 1600,
    quality: 0.8,
    skipUnderBytes: 220 * 1024,
    thumbnailMaxWidth: 640,
    thumbnailMaxHeight: 640,
    thumbnailQuality: 0.72,
  },
};

export type OptimizedUploadAsset = {
  file: File;
  thumbnailFile?: File;
};

export async function prepareUploadImageAssets(file: File, category: string): Promise<OptimizedUploadAsset> {
  if (!file.type.startsWith("image/")) {
    return { file };
  }

  if (file.type === "image/gif") {
    return { file };
  }

  const rule = IMAGE_RULES[category] ?? DEFAULT_RULE;

  try {
    const image = await loadImage(file);
    const optimizedFile = await buildOptimizedFile(file, image, rule);
    const thumbnailFile = await buildThumbnailFile(optimizedFile, image, rule);

    return {
      file: optimizedFile,
      ...(thumbnailFile ? { thumbnailFile } : {}),
    };
  } catch {
    return { file };
  }
}

async function buildOptimizedFile(file: File, image: HTMLImageElement, rule: ImageOptimizationRule) {
  const { width, height, scaled } = calculateTargetSize(image.width, image.height, rule.maxWidth, rule.maxHeight);

  if (!scaled && file.size <= rule.skipUnderBytes) {
    return file;
  }

  const blob = await renderImageBlob(image, width, height, "image/webp", rule.quality);
  if (!blob) {
    return file;
  }

  const optimizedFile = new File([blob], replaceFileExtension(file.name, ".webp"), {
    type: "image/webp",
    lastModified: Date.now(),
  });

  if (optimizedFile.size >= file.size * 0.92 && !scaled) {
    return file;
  }

  return optimizedFile;
}

async function buildThumbnailFile(file: File, image: HTMLImageElement, rule: ImageOptimizationRule) {
  const { width, height } = calculateTargetSize(
    image.width,
    image.height,
    rule.thumbnailMaxWidth,
    rule.thumbnailMaxHeight,
  );
  const mimeType = normalizeMimeType(file.type);
  const extension = extractExtension(file.name);
  const blob = await renderImageBlob(image, width, height, mimeType, rule.thumbnailQuality);
  if (!blob) {
    return undefined;
  }

  return new File([blob], replaceFileExtension(file.name, `_thumb${extension}`), {
    type: mimeType,
    lastModified: Date.now(),
  });
}

function calculateTargetSize(sourceWidth: number, sourceHeight: number, maxWidth: number, maxHeight: number) {
  const widthRatio = maxWidth / sourceWidth;
  const heightRatio = maxHeight / sourceHeight;
  const scale = Math.min(widthRatio, heightRatio, 1);

  return {
    width: Math.max(1, Math.round(sourceWidth * scale)),
    height: Math.max(1, Math.round(sourceHeight * scale)),
    scaled: scale < 1,
  };
}

function loadImage(file: File) {
  return new Promise<HTMLImageElement>((resolve, reject) => {
    const objectUrl = URL.createObjectURL(file);
    const image = new Image();

    image.onload = () => {
      URL.revokeObjectURL(objectUrl);
      resolve(image);
    };

    image.onerror = () => {
      URL.revokeObjectURL(objectUrl);
      reject(new Error("Failed to load image"));
    };

    image.src = objectUrl;
  });
}

async function renderImageBlob(
  image: HTMLImageElement,
  width: number,
  height: number,
  type: string,
  quality: number,
) {
  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;

  const context = canvas.getContext("2d");
  if (!context) {
    return null;
  }

  context.drawImage(image, 0, 0, width, height);
  return canvasToBlob(canvas, type, quality);
}

function canvasToBlob(canvas: HTMLCanvasElement, type: string, quality: number) {
  return new Promise<Blob | null>((resolve) => {
    canvas.toBlob((blob) => resolve(blob), type, quality);
  });
}

function extractExtension(filename: string) {
  const dotIndex = filename.lastIndexOf(".");
  if (dotIndex < 0) {
    return ".webp";
  }
  return filename.slice(dotIndex);
}

function replaceFileExtension(filename: string, extension: string) {
  const dotIndex = filename.lastIndexOf(".");
  if (dotIndex < 0) {
    return `${filename}${extension}`;
  }
  return `${filename.slice(0, dotIndex)}${extension}`;
}

function normalizeMimeType(mimeType: string) {
  if (mimeType === "image/jpeg" || mimeType === "image/png" || mimeType === "image/webp") {
    return mimeType;
  }
  return "image/webp";
}
