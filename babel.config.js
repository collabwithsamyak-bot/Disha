module.exports = function (api) {
  const isBundler = api.caller((caller) =>
    Boolean(caller && (caller.name === 'metro' || caller.bundler === 'metro'))
  );
  return {
    presets: [
      [
        'babel-preset-expo',
        {
          reanimated: isBundler,
        },
      ],
    ],
  };
};
